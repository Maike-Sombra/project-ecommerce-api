package com.umbrastack.ecommerce.services;

import com.umbrastack.ecommerce.domain.User;
import com.umbrastack.ecommerce.domain.enums.UserRole;
import com.umbrastack.ecommerce.repositories.UserRepository;
import com.umbrastack.ecommerce.services.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    public User authenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new AccessDeniedException("Usuário não autenticado.");
        }

        // Aproveita o User já carregado pelo SecurityFilter (0 queries extras no banco)
        if (authentication.getPrincipal() instanceof User user) {
            return user;
        }

        // Fallback seguro (útil para contextos de teste com @WithMockUser)
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Usuário autenticado não encontrado."));
    }

    public void validateSelfOrAdmin(Long targetUserId) {
        User me = authenticated();
        if (me.getUserRole() != UserRole.ADMIN && !me.getId().equals(targetUserId)) {
            throw new AccessDeniedException("Acesso negado: você não tem permissão para acessar este recurso.");
        }
    }
}

