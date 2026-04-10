package org.example.presentation.controller;

import jakarta.validation.Valid;
import org.example.application.service.UserService;
import org.example.presentation.dto.user.CreateUserRequest;
import org.example.presentation.dto.user.UserResponse;
import org.example.presentation.mapper.ApiMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final ApiMapper apiMapper;

    public UserController(UserService userService, ApiMapper apiMapper) {
        this.userService = userService;
        this.apiMapper = apiMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return apiMapper.toUserResponse(userService.create(request));
    }

    @GetMapping
    public List<UserResponse> getAll() {
        return userService.getAll().stream()
                .map(apiMapper::toUserResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        return apiMapper.toUserResponse(userService.getById(id));
    }
}
