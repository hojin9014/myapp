package com.example.backend.collaboration.team.repository;

import com.example.backend.collaboration.team.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 팀 멤버 데이터 접근 계층이다.
 */
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    long countByTeamId(Long teamId);

    boolean existsByTeamIdAndUserId(Long teamId, Long userId);

    List<TeamMember> findByTeamIdOrderByJoinedAtAsc(Long teamId);

    void deleteByTeamId(Long teamId);
}
