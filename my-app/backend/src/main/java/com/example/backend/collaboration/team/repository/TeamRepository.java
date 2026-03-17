package com.example.backend.collaboration.team.repository;

import com.example.backend.collaboration.team.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 팀 데이터 접근 계층이다.
 */
public interface TeamRepository extends JpaRepository<Team, Long> {
}
