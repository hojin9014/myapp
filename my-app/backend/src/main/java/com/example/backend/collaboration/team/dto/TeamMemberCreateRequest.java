package com.example.backend.collaboration.team.dto;

import com.example.backend.collaboration.team.entity.TeamRole;

/**
 * 팀 멤버 추가 요청 DTO다.
 */
public record TeamMemberCreateRequest(
        Long userId,
        TeamRole role
) {
}
