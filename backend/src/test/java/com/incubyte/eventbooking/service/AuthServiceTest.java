package com.incubyte.eventbooking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.incubyte.eventbooking.dto.AuthResponse;
import com.incubyte.eventbooking.dto.LoginRequest;
import com.incubyte.eventbooking.dto.RegisterRequest;
import com.incubyte.eventbooking.entity.Role;
import com.incubyte.eventbooking.entity.User;
import com.incubyte.eventbooking.exception.DuplicateResourceException;
import com.incubyte.eventbooking.repository.UserRepository;
import com.incubyte.eventbooking.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void register_validRequest_hashesPasswordSavesUserAndReturnsToken() {
        RegisterRequest request = new RegisterRequest("Pritam Shinde", "pritam@example.com", "secret123");
        when(userRepository.existsByEmailIgnoreCase("pritam@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("mock.jwt.token");

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User persistedUser = userCaptor.getValue();

        assertThat(persistedUser.getName()).isEqualTo("Pritam Shinde");
        assertThat(persistedUser.getEmail()).isEqualTo("pritam@example.com");
        assertThat(persistedUser.getPasswordHash()).isEqualTo("$2a$10$hashedPassword");
        assertThat(persistedUser.getRole()).isEqualTo(Role.USER);

        assertThat(response.token()).isEqualTo("mock.jwt.token");
        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("pritam@example.com");
        assertThat(response.role()).isEqualTo("USER");
    }

    @Test
    void register_duplicateEmail_throwsDuplicateResourceException() {
        RegisterRequest request = new RegisterRequest("Pritam", "pritam@example.com", "secret123");
        when(userRepository.existsByEmailIgnoreCase("pritam@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_validCredentials_returnsTokenAndUserProfile() {
        User user = new User("Pritam Shinde", "pritam@example.com", "$2a$10$hashedPassword", Role.USER);
        user.setId(5L);
        when(userRepository.findByEmailIgnoreCase("pritam@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "$2a$10$hashedPassword")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("valid.jwt.token");

        AuthResponse response = authService.login(new LoginRequest("pritam@example.com", "secret123"));

        assertThat(response.token()).isEqualTo("valid.jwt.token");
        assertThat(response.id()).isEqualTo(5L);
        assertThat(response.role()).isEqualTo("USER");
    }

    @Test
    void login_unknownEmail_throwsBadCredentialsException() {
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("unknown@example.com", "secret123")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void login_wrongPassword_throwsBadCredentialsException() {
        User user = new User("Pritam", "pritam@example.com", "$2a$10$hashedPassword", Role.USER);
        when(userRepository.findByEmailIgnoreCase("pritam@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpass", "$2a$10$hashedPassword")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("pritam@example.com", "wrongpass")))
                .isInstanceOf(BadCredentialsException.class);
    }
}