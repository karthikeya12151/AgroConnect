
package com.agroconnect.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.agroconnect.dto.AuthResponse;
import com.agroconnect.dto.LoginRequest;
import com.agroconnect.dto.RegisterRequest;
import com.agroconnect.entity.Role;
import com.agroconnect.entity.User;
import com.agroconnect.repository.UserRepository;
import com.agroconnect.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {

        registerRequest = new RegisterRequest();
        registerRequest.setFullName("Test Farmer");
        registerRequest.setEmail("farmer@test.com");
        registerRequest.setPassword("Password@123");
        registerRequest.setPhone("9876543210");
        registerRequest.setRole(Role.FARMER);

        loginRequest = new LoginRequest();
        loginRequest.setEmail("farmer@test.com");
        loginRequest.setPassword("Password@123");
    }

    @Test
    void registerFarmerSuccessfully() {

        when(userRepository.existsByEmail("farmer@test.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(1L);
                    return user;
                });

        when(jwtService.generateToken("farmer@test.com"))
                .thenReturn("test-jwt-token");

        AuthResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Test Farmer", response.getFullName());
        assertEquals("farmer@test.com", response.getEmail());
        assertEquals(Role.FARMER, response.getRole());
        assertEquals("test-jwt-token", response.getToken());

        ArgumentCaptor<User> captor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertEquals("encoded-password", savedUser.getPasswordHash());
        assertEquals(Role.FARMER, savedUser.getRole());

        verify(passwordEncoder).encode("Password@123");
        verify(jwtService).generateToken("farmer@test.com");
    }

    @Test
    void registerBuyerSuccessfully() {

        registerRequest.setRole(Role.BUYER);

        when(userRepository.existsByEmail("farmer@test.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(2L);
                    return user;
                });

        when(jwtService.generateToken("farmer@test.com"))
                .thenReturn("buyer-jwt-token");

        AuthResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals(2L, response.getId());
        assertEquals(Role.BUYER, response.getRole());
        assertEquals("buyer-jwt-token", response.getToken());

        verify(userRepository).save(any(User.class));
    }

    @Test
    void registrationFailsWhenEmailAlreadyExists() {

        when(userRepository.existsByEmail("farmer@test.com"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(registerRequest)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void adminRegistrationIsRejected() {

        registerRequest.setRole(Role.ADMIN);

        when(userRepository.existsByEmail("farmer@test.com"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.register(registerRequest)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void loginSuccessfully() {

        User user = new User();
        user.setId(1L);
        user.setFullName("Test Farmer");
        user.setEmail("farmer@test.com");
        user.setPasswordHash("encoded-password");
        user.setRole(Role.FARMER);
        user.setEnabled(true);

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.of(user));

        when(jwtService.generateToken("farmer@test.com"))
                .thenReturn("login-jwt-token");

        AuthResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Test Farmer", response.getFullName());
        assertEquals("farmer@test.com", response.getEmail());
        assertEquals(Role.FARMER, response.getRole());
        assertEquals("login-jwt-token", response.getToken());

        verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        );

        verify(jwtService).generateToken("farmer@test.com");
    }

    @Test
    void loginFailsWithInvalidCredentials() {

        when(authenticationManager.authenticate(
                any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        assertThrows(
                BadCredentialsException.class,
                () -> authService.login(loginRequest)
        );

        verify(userRepository, never()).findByEmail(any());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    void loginFailsWhenUserDoesNotExist() {

        when(userRepository.findByEmail("farmer@test.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(loginRequest)
        );

        verify(authenticationManager).authenticate(
                any(UsernamePasswordAuthenticationToken.class)
        );

        verify(jwtService, never()).generateToken(any());
    }
}
