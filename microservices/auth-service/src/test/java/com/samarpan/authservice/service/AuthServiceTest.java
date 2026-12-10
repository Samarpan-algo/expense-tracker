package com.samarpan.authservice.service;

import com.samarpan.authservice.dto.AuthResponse;
import com.samarpan.authservice.dto.LoginRequest;
import com.samarpan.authservice.dto.SignupRequest;
import com.samarpan.authservice.entity.RefreshToken;
import com.samarpan.authservice.entity.User;
import com.samarpan.authservice.exception.DuplicateResourceException;
import com.samarpan.authservice.exception.InvalidCredentialsException;
import com.samarpan.authservice.repository.UserRepository;
import com.samarpan.authservice.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
        when(jwtService.generateToken(eq("alice"), any())).thenReturn("access-jwt");
        when(refreshTokenService.createOrReplace(any())).thenReturn(refreshToken("refresh-uuid"));

        AuthResponse response = authService.signup(
                new SignupRequest("alice", "secret123", "a@example.com", "Alice"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getPassword()).isEqualTo("hashed"); // never the plain password
        assertThat(response).isEqualTo(new AuthResponse("access-jwt", "refresh-uuid", "alice"));
    }

    @Test
    void loginWithValidCredentialsReturnsTokensWithUserId() {
        User alice = user(7L, "alice", "hashed");
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(alice));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken("alice", 7L)).thenReturn("access-jwt");
        when(refreshTokenService.createOrReplace(alice)).thenReturn(refreshToken("refresh-uuid"));

        AuthResponse response = authService.login(new LoginRequest("alice", "secret123"));

        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isEqualTo("refresh-uuid");
    }

    @Test
    void loginWithWrongPasswordThrowsInvalidCredentials() {
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user(7L, "alice", "hashed")));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
        verifyNoInteractions(jwtService, refreshTokenService);
    }

    private static User user(Long id, String username, String passwordHash) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setPassword(passwordHash);
        return user;
    }

    private static RefreshToken refreshToken(String value) {
        RefreshToken token = new RefreshToken();
        token.setToken(value);
        return token;
    }
}
