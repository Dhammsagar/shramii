package com.shramii.service;

import com.shramii.dto.AuthResponse;
import com.shramii.dto.LoginRequest;
import com.shramii.dto.SignupRequest;
import com.shramii.entity.Role;
import com.shramii.entity.User;
import com.shramii.exception.ApiException;
import com.shramii.repository.UserRepository;
import com.shramii.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test: AuthService with mocked repository, encoder and JWT service. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @InjectMocks AuthService authService;

    private User customer() {
        User user = new User("Asha", "asha@test.com", "$2a$hash", Role.CUSTOMER);
        user.setId(7L);
        return user;
    }

    @Test
    void loginSucceedsWithCorrectPassword() {
        when(userRepository.findByEmail("asha@test.com")).thenReturn(Optional.of(customer()));
        when(passwordEncoder.matches("Secret@123", "$2a$hash")).thenReturn(true);
        when(jwtService.generateToken(7L, "asha@test.com", Role.CUSTOMER)).thenReturn("jwt-token");

        AuthResponse response = authService.login(new LoginRequest("Asha@Test.com ", "Secret@123"));

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void loginFailsWithWrongPassword() {
        when(userRepository.findByEmail("asha@test.com")).thenReturn(Optional.of(customer()));
        when(passwordEncoder.matches("wrong", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("asha@test.com", "wrong")))
                .isInstanceOf(ApiException.class)
                .hasMessage("Invalid email or password")
                .extracting(e -> ((ApiException) e).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void signupRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("asha@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(new SignupRequest("Asha", "asha@test.com", "Secret@123")))
                .isInstanceOf(ApiException.class)
                .hasMessage("Email is already registered");
        verify(userRepository, never()).save(any());
    }
}
