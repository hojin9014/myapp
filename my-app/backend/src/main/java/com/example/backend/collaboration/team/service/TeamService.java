package com.example.backend.collaboration.team.service;

import com.example.backend.collaboration.schedule.repository.ScheduleRepository;
import com.example.backend.collaboration.team.dto.TeamCreateRequest;
import com.example.backend.collaboration.team.dto.TeamResponse;
import com.example.backend.collaboration.team.dto.TeamUpdateRequest;
import com.example.backend.collaboration.team.entity.Team;
import com.example.backend.collaboration.team.exception.TeamNotFoundException;
import com.example.backend.collaboration.team.repository.TeamMemberRepository;
import com.example.backend.collaboration.team.repository.TeamRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 팀 생성/조회/수정/삭제와 관련된 비즈니스 로직을 담당한다.
 */
@Service
@Transactional(readOnly = true)
public class TeamService {

    private static final int MAX_TEAM_NAME_LENGTH = 100;

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final ScheduleRepository scheduleRepository;

    public TeamService(
            TeamRepository teamRepository,
            TeamMemberRepository teamMemberRepository,
            ScheduleRepository scheduleRepository
    ) {
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.scheduleRepository = scheduleRepository;
    }

    @Transactional
    public TeamResponse create(TeamCreateRequest request) {
        validateRequest(request.name());

        Team savedTeam = teamRepository.save(new Team(
                request.name().trim(),
                trimNullable(request.description())
        ));

        return TeamResponse.from(savedTeam, 0);
    }

    public List<TeamResponse> findAll() {
        return teamRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .map(team -> TeamResponse.from(team, teamMemberRepository.countByTeamId(team.getId())))
                .toList();
    }

    public TeamResponse findById(Long teamId) {
        Team team = getTeam(teamId);
        return TeamResponse.from(team, teamMemberRepository.countByTeamId(team.getId()));
    }

    @Transactional
    public TeamResponse update(Long teamId, TeamUpdateRequest request) {
        validateRequest(request.name());

        Team team = getTeam(teamId);
        team.update(request.name().trim(), trimNullable(request.description()));

        return TeamResponse.from(team, teamMemberRepository.countByTeamId(team.getId()));
    }

    @Transactional
    public void delete(Long teamId) {
        Team team = getTeam(teamId);

        // 팀 삭제 시 하위 협업 데이터도 함께 정리해서 외래 키 충돌을 막는다.
        scheduleRepository.deleteByTeamId(teamId);
        teamMemberRepository.deleteByTeamId(teamId);
        teamRepository.delete(team);
    }

    /**
     * 다른 서비스에서 팀 엔티티가 필요할 때 재사용한다.
     */
    public Team getTeam(Long teamId) {
        return teamRepository.findById(teamId)
                .orElseThrow(() -> new TeamNotFoundException(teamId));
    }

    private void validateRequest(String name) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("팀 이름은 비어 있을 수 없습니다.");
        }

        if (name.trim().length() > MAX_TEAM_NAME_LENGTH) {
            throw new IllegalArgumentException("팀 이름은 100자를 초과할 수 없습니다.");
        }
    }

    private String trimNullable(String value) {
        return value == null ? null : value.trim();
    }
}
