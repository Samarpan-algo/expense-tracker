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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    // Constructor injection: dependencies are final and easy to mock in tests.
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username '" + request.username() + "' is already taken");
        }

        User user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password())); // BCrypt hash
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        userRepository.save(user);

        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest request) {
        // Same message for "no such user" and "wrong password", so nobody can probe usernames.
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(InvalidCredentialsException::new);
        // BCrypt: hash the typed password with the stored salt and compare.
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException();
        }
        return issueTokens(user);
    }

    public AuthResponse refresh(String refreshToken) {
        RefreshToken rotated = refreshTokenService.verifyAndRotate(refreshToken);
        User user = rotated.getUser();
        return new AuthResponse(jwtService.generateToken(user.getUsername(), user.getId()),
                rotated.getToken(), user.getUsername());
    }

    public void logout(String refreshToken) {
        refreshTokenService.delete(refreshToken);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateToken(user.getUsername(), user.getId());
        RefreshToken refreshToken = refreshTokenService.createOrReplace(user);
        return new AuthResponse(accessToken, refreshToken.getToken(), user.getUsername());
    }
}
