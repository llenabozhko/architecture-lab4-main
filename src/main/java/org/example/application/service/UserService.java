package org.example.application.service;

import org.example.application.exception.BusinessRuleException;
import org.example.application.exception.NotFoundException;
import org.example.data.entity.UserEntity;
import org.example.data.repository.UserRepository;
import org.example.presentation.dto.user.CreateUserRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserEntity create(CreateUserRequest request) {
        if (userRepository.findByUsername(request.getUsername()).isPresent()) {
            throw new BusinessRuleException("Username already exists");
        }

        UserEntity user = UserEntity.builder()
                .username(request.getUsername())
                .surname(request.getSurname())
                .name(request.getName())
                .isPremium(Boolean.TRUE.equals(request.getIsPremium()))
                .password(request.getPassword())
                .build();

        return userRepository.save(user);
    }

    public List<UserEntity> getAll() {
        return userRepository.findAll();
    }

    public UserEntity getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User with id " + id + " not found"));
    }
}
