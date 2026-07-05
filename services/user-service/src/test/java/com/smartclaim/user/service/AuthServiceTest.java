package com.smartclaim.user.service;

import com.smartclaim.common.security.JwtTokenProvider;
import com.smartclaim.user.dto.AuthResponse;
import com.smartclaim.user.dto.LoginRequest;
import com.smartclaim.user.dto.RegisterRequest;
import com.smartclaim.user.entity.Role;
import com.smartclaim.user.entity.User;
import com.smartclaim.user.exception.EmailAlreadyExistsException;
import com.smartclaim.user.exception.InvalidCredentialsException;
import com.smartclaim.user.repository.RoleRepository;
import com.smartclaim.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private AuthService authService;
    private Role customerRole;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleRepository, passwordEncoder, jwtTokenProvider);
        customerRole = new Role("CUSTOMER");
    }

    @Test
    void register_createsUserWithCustomerRole_whenEmailNotTaken() {
        RegisterRequest request = new RegisterRequest("new@example.com", "password123", "New Customer", "555-1234");
        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("hashed-password");
        when(roleRepository.findByName("CUSTOMER")).thenReturn(Optional.of(customerRole));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User savedUser = invocation.getArgument(0);
            ReflectionTestUtils.setField(savedUser, "id", UUID.randomUUID());
            return savedUser;
        });
        when(jwtTokenProvider.generateToken(anyString(), anyString(), anyList())).thenReturn("signed-jwt");

        AuthResponse response = authService.register(request);

        assertThat(response.token()).isEqualTo("signed-jwt");
        assertThat(response.email()).isEqualTo("new@example.com");
        assertThat(response.roles()).containsExactly("CUSTOMER");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_throwsEmailAlreadyExists_whenEmailTaken() {
        RegisterRequest request = new RegisterRequest("taken@example.com", "password123", "Someone", null);
        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void login_returnsAuthResponse_whenCredentialsAreValid() {
        User user = new User("existing@example.com", "hashed-password", "Existing User", null);
        user.addRole(customerRole);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        LoginRequest request = new LoginRequest("existing@example.com", "password123");

        when(userRepository.findByEmail("existing@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed-password")).thenReturn(true);
        when(jwtTokenProvider.generateToken(anyString(), anyString(), anyList())).thenReturn("signed-jwt");

        AuthResponse response = authService.login(request);

        assertThat(response.token()).isEqualTo("signed-jwt");
        assertThat(response.roles()).containsExactly("CUSTOMER");
    }

    @Test
    void login_throwsInvalidCredentials_whenUserNotFound() {
        LoginRequest request = new LoginRequest("missing@example.com", "password123");
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void login_throwsInvalidCredentials_whenPasswordDoesNotMatch() {
        User user = new User("existing@example.com", "hashed-password", "Existing User", null);
        LoginRequest request = new LoginRequest("existing@example.com", "wrong-password");

        when(userRepository.findByEmail("existing@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void register_throwsIllegalState_whenDefaultRoleMissing() {
        RegisterRequest request = new RegisterRequest("new@example.com", "password123", "New Customer", null);
        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("hashed-password");
        when(roleRepository.findByName("CUSTOMER")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.register(request)).isInstanceOf(IllegalStateException.class);
    }
}
