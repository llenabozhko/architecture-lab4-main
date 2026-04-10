package org.example.application.service;

import org.example.application.exception.BadRequestException;
import org.example.application.exception.NotFoundException;
import org.example.data.entity.UserEntity;
import org.example.data.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class AuthContextService {

    private final UserRepository userRepository;

    public AuthContextService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserEntity requireUser(Long userId) {
        if (userId == null) {
            throw new BadRequestException("Header X-User-Id is required");
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User with id " + userId + " not found"));
    }
}
