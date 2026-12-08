package com.samarpan.expensetracker.service;

import com.samarpan.expensetracker.dto.UserResponse;
import com.samarpan.expensetracker.entity.User;
import com.samarpan.expensetracker.exception.ResourceNotFoundException;
import com.samarpan.expensetracker.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * The logged-in user. JwtAuthFilter put the username into the SecurityContext,
     * so the client can never choose whose data it reads.
     */
    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public UserResponse getCurrentUserProfile() {
        User user = getCurrentUser();
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getCreatedAt());
    }
}
