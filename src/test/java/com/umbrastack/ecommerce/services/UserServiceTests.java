package com.umbrastack.ecommerce.services;

import com.umbrastack.ecommerce.domain.User;
import com.umbrastack.ecommerce.dto.UserInsertDTO;
import com.umbrastack.ecommerce.dto.UserResponseDTO;
import com.umbrastack.ecommerce.dto.UserUpdateDTO;
import com.umbrastack.ecommerce.repositories.UserRepository;
import com.umbrastack.ecommerce.services.exceptions.ResourceNotFoundException;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {

    @InjectMocks
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthService authService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User(1L, "Maria Brown", "maria@gmail.com", "988888888", "encodedPassword");
    }

    @Test
    @DisplayName("findMe deve retornar os dados do usuário autenticado")
    void findMeShouldReturnAuthenticatedUser() {
        when(authService.authenticated()).thenReturn(user);

        UserResponseDTO result = userService.findMe();

        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals("maria@gmail.com", result.email());
        verify(authService, times(1)).authenticated();
    }

    @Test
    @DisplayName("findById deve retornar UserResponseDTO quando usuário for o próprio titular ou ADMIN")
    void findByIdShouldReturnUserWhenAuthorized() {
        doNothing().when(authService).validateSelfOrAdmin(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponseDTO result = userService.findById(1L);

        assertNotNull(result);
        assertEquals(1L, result.id());
        verify(authService, times(1)).validateSelfOrAdmin(1L);
    }

    @Test
    @DisplayName("findById deve lançar AccessDeniedException quando CLIENT tentar acessar perfil de outro usuário")
    void findByIdShouldThrowAccessDeniedExceptionWhenUnauthorized() {
        doThrow(new AccessDeniedException("Acesso negado")).when(authService).validateSelfOrAdmin(2L);

        assertThrows(AccessDeniedException.class, () -> userService.findById(2L));
        verify(userRepository, never()).findById(any());
    }

    @Test
    @DisplayName("findById deve lançar ResourceNotFoundException quando ID não existir e acesso for permitido")
    void findByIdShouldThrowResourceNotFoundExceptionWhenIdDoesNotExist() {
        doNothing().when(authService).validateSelfOrAdmin(99L);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.findById(99L));
    }

    @Test
    @DisplayName("insert deve criptografar a senha e salvar novo usuário")
    void insertShouldEncodePasswordAndSaveUser() {
        UserInsertDTO dto = new UserInsertDTO("Carlos Silva", "carlos@gmail.com", "989999999", "123456");
        when(passwordEncoder.encode("123456")).thenReturn("hashed123456");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        UserResponseDTO result = userService.insert(dto);

        assertNotNull(result);
        assertEquals(2L, result.id());
        assertEquals("carlos@gmail.com", result.email());
        verify(passwordEncoder, times(1)).encode("123456");
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("update deve atualizar dados cadastrais quando usuário for titular ou ADMIN")
    void updateShouldUpdateUserWhenAuthorized() {
        UserUpdateDTO dto = new UserUpdateDTO("Maria Atualizada", "maria.nova@gmail.com", "987777777");
        doNothing().when(authService).validateSelfOrAdmin(1L);
        when(userRepository.getReferenceById(1L)).thenReturn(user);

        UserResponseDTO result = userService.update(1L, dto);

        assertNotNull(result);
        assertEquals("Maria Atualizada", result.name());
        assertEquals("maria.nova@gmail.com", result.email());
    }

    @Test
    @DisplayName("update deve lançar AccessDeniedException quando CLIENT tentar alterar outro usuário")
    void updateShouldThrowAccessDeniedExceptionWhenUnauthorized() {
        UserUpdateDTO dto = new UserUpdateDTO("Hacker", "hacker@gmail.com", "980000000");
        doThrow(new AccessDeniedException("Acesso negado")).when(authService).validateSelfOrAdmin(2L);

        assertThrows(AccessDeniedException.class, () -> userService.update(2L, dto));
        verify(userRepository, never()).getReferenceById(any());
    }

    @Test
    @DisplayName("update deve lançar ResourceNotFoundException quando referência não existir no banco")
    void updateShouldThrowResourceNotFoundExceptionWhenEntityNotFound() {
        UserUpdateDTO dto = new UserUpdateDTO("Inexistente", "naoexiste@gmail.com", "980000000");
        doNothing().when(authService).validateSelfOrAdmin(99L);
        when(userRepository.getReferenceById(99L)).thenThrow(EntityNotFoundException.class);

        assertThrows(ResourceNotFoundException.class, () -> userService.update(99L, dto));
    }

    @Test
    @DisplayName("delete deve remover usuário quando ID existir")
    void deleteShouldDeleteUserWhenIdExists() {
        when(userRepository.existsById(1L)).thenReturn(true);
        doNothing().when(userRepository).deleteById(1L);

        assertDoesNotThrow(() -> userService.delete(1L));
        verify(userRepository, times(1)).deleteById(1L);
    }

    @Test
    @DisplayName("delete deve lançar ResourceNotFoundException quando ID não existir")
    void deleteShouldThrowResourceNotFoundExceptionWhenIdDoesNotExist() {
        when(userRepository.existsById(99L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> userService.delete(99L));
        verify(userRepository, never()).deleteById(any());
    }
}
