package com.example.backend.post.dto;

public record PostUpdateRequest(
        String title,
        String content
) {
}
