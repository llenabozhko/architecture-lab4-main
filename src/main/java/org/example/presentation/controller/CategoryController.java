package org.example.presentation.controller;

import jakarta.validation.Valid;
import org.example.application.service.CategoryService;
import org.example.presentation.dto.category.CategoryRequest;
import org.example.presentation.dto.category.CategoryResponse;
import org.example.presentation.mapper.ApiMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final ApiMapper apiMapper;

    public CategoryController(CategoryService categoryService, ApiMapper apiMapper) {
        this.categoryService = categoryService;
        this.apiMapper = apiMapper;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request) {
        return apiMapper.toCategoryResponse(categoryService.create(request));
    }

    @GetMapping
    public List<CategoryResponse> getAll() {
        return categoryService.getAll().stream()
                .map(apiMapper::toCategoryResponse)
                .toList();
    }

    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return apiMapper.toCategoryResponse(categoryService.update(id, request));
    }
}
