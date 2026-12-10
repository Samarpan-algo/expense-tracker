package com.samarpan.authservice.service;

import com.samarpan.authservice.dto.UserResponse;
import com.samarpan.authservice.entity.User;
import com.samarpan.authservice.exception.ResourceNotFoundException;
import com.samarpan.authservice.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** userId comes from the X-User-Id header, which only the gateway sets (from the JWT). */
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(),
                user.getFullName(), user.getCreatedAt());
    }
}
