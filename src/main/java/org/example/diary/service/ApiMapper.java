package org.example.diary.service;

import org.example.diary.repository.model.CategoryEntity;
import org.example.diary.repository.model.NoteEntity;
import org.example.account.repository.model.UserEntity;
import org.example.account.api.dto.UserResponse;
import org.example.diary.api.dto.CategoryResponse;
import org.example.diary.api.dto.PageResponse;
import org.example.diary.api.dto.NoteResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Comparator;

@Component
public class ApiMapper {

    public UserResponse toUserResponse(UserEntity entity) {
        return UserResponse.builder()
                .id(entity.getId())
                .username(entity.getUsername())
                .surname(entity.getSurname())
                .name(entity.getName())
                .isPremium(entity.isPremium())
                .build();
    }

    public CategoryResponse toCategoryResponse(CategoryEntity entity) {
        return CategoryResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .build();
    }

    public NoteResponse toNoteResponse(NoteEntity entity) {
        return NoteResponse.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .content(entity.getContent())
                .createdAt(entity.getCreatedAt())
                .authors(entity.getAuthors().stream()
                        .map(UserEntity::getId)
                        .sorted()
                        .toList())
                .categoryIds(entity.getCategories().stream()
                        .map(CategoryEntity::getId)
                        .sorted(Comparator.naturalOrder())
                        .toList())
                .visibility(entity.getVisibility().name().toLowerCase())
                .build();
    }

    public <T> PageResponse<T> toPageResponse(Page<T> page) {
        return PageResponse.<T>builder()
                .content(page.getContent())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }
}
