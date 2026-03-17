package com.example.backend.collaboration.team.dto;

import com.example.backend.collaboration.team.entity.Team;

import java.time.LocalDateTime;

/**
 * 팀 응답 DTO다.
 */
public record TeamResponse(
        Long id,
        String name,
        String description,
        long memberCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static TeamResponse from(Team team, long memberCount) {
        return new TeamResponse(
                team.getId(),
                team.getName(),
                team.getDescription(),
                memberCount,
                team.getCreatedAt(),
                team.getUpdatedAt()
        );
    }
}
