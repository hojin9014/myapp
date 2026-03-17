package com.example.backend.collaboration.user.dto;

import com.example.backend.collaboration.user.entity.User;

import java.time.LocalDateTime;

/**
 * 사용자 응답 DTO다.
 */
public record UserResponse(
        Long id,
        String name,
        String email,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
