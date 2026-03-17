package com.example.backend.collaboration.user.dto;

/**
 * 사용자 생성 요청 DTO다.
 */
public record UserCreateRequest(
        String name,
        String email
) {
}
