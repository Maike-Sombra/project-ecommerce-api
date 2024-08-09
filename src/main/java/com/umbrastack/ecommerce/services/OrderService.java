package com.umbrastack.ecommerce.services;


import com.umbrastack.ecommerce.domain.*;
import com.umbrastack.ecommerce.domain.enums.OrderStatus;
import com.umbrastack.ecommerce.domain.enums.UserRole;
import com.umbrastack.ecommerce.dto.OrderItemRequestDTO;
import com.umbrastack.ecommerce.dto.OrderRequestDTO;
import com.umbrastack.ecommerce.dto.OrderResponseDTO;
import com.umbrastack.ecommerce.repositories.OrderItemRepository;
import com.umbrastack.ecommerce.repositories.OrderRepository;
import com.umbrastack.ecommerce.repositories.ProductRepository;
import com.umbrastack.ecommerce.repositories.UserRepository;
import com.umbrastack.ecommerce.services.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderItemRepository orderItemRepository;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public Page<OrderResponseDTO> findAll(Pageable pageable){
        User me = authService.authenticated();
        if (me.getUserRole() == UserRole.ADMIN) {
            return orderRepository.findAll(pageable).map(OrderResponseDTO::new);
        }
        return orderRepository.findByClientId(me.getId(), pageable).map(OrderResponseDTO::new);
    }

    @Transactional(readOnly = true)
    public OrderResponseDTO findById(Long id){
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        authService.validateSelfOrAdmin(order.getClient().getId());
        return new OrderResponseDTO(order);
    }

    // 1. A ROTA DE CHECKOUT (COMPRA)
    @Transactional
    public OrderResponseDTO insert(OrderRequestDTO dto){
        Order order = new Order();
        order.setMoment(Instant.now());
        order.setOrderStatus(OrderStatus.WAITING_PAYMENT);

        //busca real para garantir a integridade antes de associar ao pedido
        User client = authService.authenticated();
        order.setClient(client);
        //salvar o pedido pra gerar o ID
        order = orderRepository.save(order);
        for (OrderItemRequestDTO itemRequestDTO : dto.items()){
            Product product = productRepository.findById(itemRequestDTO.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Produto de ID " + itemRequestDTO.productId() + " não encontrado."));
            OrderItem orderItem = new OrderItem(order, product, itemRequestDTO.quantity(), product.getPrice());
            orderItemRepository.save(orderItem);
            order.getItems().add(orderItem);
        }
        return new OrderResponseDTO(order);
    }

    @Transactional
    public OrderResponseDTO registerPayment(Long id){
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(id));
        authService.validateSelfOrAdmin(order.getClient().getId());

        if (order.getOrderStatus() != OrderStatus.WAITING_PAYMENT){
            throw new IllegalStateException("Operação Inválida: Este pedido já foi pago ou cancelado.");
        }

        Payment payment = new Payment(null,Instant.now(),order);
        order.setPayment(payment);
        order.setOrderStatus(OrderStatus.PAID);

        //salvar e dar flush força o hibernate a sicronizar a árvore de objetos e calcular o ID do Payment
        order = orderRepository.saveAndFlush(order);

        return new OrderResponseDTO(order);
    }
}
