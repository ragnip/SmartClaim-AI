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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String DEFAULT_ROLE = "CUSTOMER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                        RoleRepository roleRepository,
                        PasswordEncoder passwordEncoder,
                        JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException(request.email());
        }

        User user = new User(
                request.email(),
                passwordEncoder.encode(request.password()),
                request.fullName(),
                request.phone()
        );

        Role defaultRole = roleRepository.findByName(DEFAULT_ROLE)
                .orElseThrow(() -> new IllegalStateException("Default role " + DEFAULT_ROLE + " is missing - check Flyway seed data"));
        user.addRole(defaultRole);

        User saved = userRepository.save(user);
        return buildAuthResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        var roleNames = user.getRoles().stream().map(Role::getName).toList();
        String token = jwtTokenProvider.generateToken(user.getId().toString(), user.getEmail(), roleNames);
        return new AuthResponse(token, user.getId().toString(), user.getEmail(), roleNames);
    }
}
