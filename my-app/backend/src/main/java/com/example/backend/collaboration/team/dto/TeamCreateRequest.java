package com.example.backend.collaboration.team.dto;

/**
 * 팀 생성 요청 DTO다.
 */
public record TeamCreateRequest(
        String name,
        String description
) {
}
