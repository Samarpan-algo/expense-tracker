package com.samarpan.expensetracker.service;

import com.samarpan.expensetracker.dto.AuthResponse;
import com.samarpan.expensetracker.dto.LoginRequest;
import com.samarpan.expensetracker.dto.SignupRequest;
import com.samarpan.expensetracker.entity.RefreshToken;
import com.samarpan.expensetracker.entity.User;
import com.samarpan.expensetracker.exception.DuplicateResourceException;
import com.samarpan.expensetracker.repository.UserRepository;
import com.samarpan.expensetracker.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtService jwtService;
    @Mock RefreshTokenService refreshTokenService;

    @InjectMocks AuthService authService;

    @Test
    void signupWithTakenUsernameThrows409AndSavesNothing() {
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        assertThatThrownBy(() -> authService.signup(
                new SignupRequest("alice", "secret123", "a@example.com", "Alice")))
                .isInstanceOf(DuplicateResourceException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void signupStoresBcryptHashAndReturnsTokens() {
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(jwtService.generateToken("alice")).thenReturn("access-jwt");
        when(refreshTokenService.createOrReplace(any())).thenReturn(refreshToken("refresh-uuid"));

        AuthResponse response = authService.signup(
                new SignupRequest("alice", "secret123", "a@example.com", "Alice"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed"); // never the plain password
        assertThat(response).isEqualTo(new AuthResponse("access-jwt", "refresh-uuid", "alice"));
    }

    @Test
    void loginWithValidCredentialsReturnsTokens() {
        User alice = new User();
        alice.setUsername("alice");
        when(authenticationManager.authenticate(any())).thenReturn(mock(Authentication.class));
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(jwtService.generateToken("alice")).thenReturn("access-jwt");
        when(refreshTokenService.createOrReplace(alice)).thenReturn(refreshToken("refresh-uuid"));

        AuthResponse response = authService.login(new LoginRequest("alice", "secret123"));

        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isEqualTo("refresh-uuid");
    }

    @Test
    void loginWithWrongPasswordPropagatesBadCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "wrong")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(jwtService, refreshTokenService);
    }

    private static RefreshToken refreshToken(String value) {
        RefreshToken token = new RefreshToken();
        token.setToken(value);
        return token;
    }
}
