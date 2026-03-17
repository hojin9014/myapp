package com.example.backend.collaboration.team.service;

import com.example.backend.collaboration.team.dto.TeamMemberCreateRequest;
import com.example.backend.collaboration.team.dto.TeamMemberResponse;
import com.example.backend.collaboration.team.entity.Team;
import com.example.backend.collaboration.team.entity.TeamMember;
import com.example.backend.collaboration.team.entity.TeamRole;
import com.example.backend.collaboration.team.repository.TeamMemberRepository;
import com.example.backend.collaboration.user.entity.User;
import com.example.backend.collaboration.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 팀 멤버 등록/조회 기능을 담당한다.
 */
@Service
@Transactional(readOnly = true)
public class TeamMemberService {

    private final TeamMemberRepository teamMemberRepository;
    private final TeamService teamService;
    private final UserService userService;

    public TeamMemberService(
            TeamMemberRepository teamMemberRepository,
            TeamService teamService,
            UserService userService
    ) {
        this.teamMemberRepository = teamMemberRepository;
        this.teamService = teamService;
        this.userService = userService;
    }

    @Transactional
    public TeamMemberResponse addMember(Long teamId, TeamMemberCreateRequest request) {
        if (request.userId() == null) {
            throw new IllegalArgumentException("팀 멤버 추가 시 userId는 필수입니다.");
        }

        Team team = teamService.getTeam(teamId);
        User user = userService.getUser(request.userId());
        TeamRole role = request.role() == null ? TeamRole.MEMBER : request.role();

        if (teamMemberRepository.existsByTeamIdAndUserId(teamId, user.getId())) {
            throw new IllegalStateException("이미 팀에 등록된 사용자입니다.");
        }

        TeamMember savedMember = teamMemberRepository.save(new TeamMember(team, user, role));
        return TeamMemberResponse.from(savedMember);
    }

    public List<TeamMemberResponse> findMembers(Long teamId) {
        teamService.getTeam(teamId);

        return teamMemberRepository.findByTeamIdOrderByJoinedAtAsc(teamId).stream()
                .map(TeamMemberResponse::from)
                .toList();
    }
}
