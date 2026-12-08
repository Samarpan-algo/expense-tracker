package com.samarpan.expensetracker.service;

import com.samarpan.expensetracker.dto.AuthResponse;
import com.samarpan.expensetracker.dto.LoginRequest;
import com.samarpan.expensetracker.dto.SignupRequest;
import com.samarpan.expensetracker.entity.RefreshToken;
import com.samarpan.expensetracker.entity.User;
import com.samarpan.expensetracker.exception.DuplicateResourceException;
import com.samarpan.expensetracker.repository.UserRepository;
import com.samarpan.expensetracker.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    // Constructor injection: dependencies are final and easy to mock in tests.
    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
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
        // Spring Security loads the user and compares BCrypt hashes.
        // Wrong credentials -> BadCredentialsException -> 401 in GlobalExceptionHandler.
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        User user = userRepository.findByUsername(request.username()).orElseThrow();
        return issueTokens(user);
    }

    public AuthResponse refresh(String refreshToken) {
        RefreshToken rotated = refreshTokenService.verifyAndRotate(refreshToken);
        String username = rotated.getUser().getUsername();
        return new AuthResponse(jwtService.generateToken(username), rotated.getToken(), username);
    }

    public void logout(String refreshToken) {
        refreshTokenService.delete(refreshToken);
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateToken(user.getUsername());
        RefreshToken refreshToken = refreshTokenService.createOrReplace(user);
        return new AuthResponse(accessToken, refreshToken.getToken(), user.getUsername());
    }
}
