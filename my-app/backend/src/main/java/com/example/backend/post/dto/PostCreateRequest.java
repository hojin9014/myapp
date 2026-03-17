package com.example.backend.post.dto;

public record PostCreateRequest(
        String title,
        String content
) {
}
