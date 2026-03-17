package com.example.backend.collaboration.team.dto;

/**
 * 팀 수정 요청 DTO다.
 */
public record TeamUpdateRequest(
        String name,
        String description
) {
}
