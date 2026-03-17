package com.example.backend.collaboration.team.dto;

import com.example.backend.collaboration.team.entity.TeamMember;
import com.example.backend.collaboration.user.entity.User;

import java.time.LocalDateTime;

/**
 * 팀 멤버 응답 DTO다.
 */
public record TeamMemberResponse(
        Long id,
        Long userId,
        String userName,
        String userEmail,
        String role,
        LocalDateTime joinedAt
) {

    public static TeamMemberResponse from(TeamMember teamMember) {
        User user = teamMember.getUser();

        return new TeamMemberResponse(
                teamMember.getId(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                teamMember.getRole().name(),
                teamMember.getJoinedAt()
        );
    }
}
