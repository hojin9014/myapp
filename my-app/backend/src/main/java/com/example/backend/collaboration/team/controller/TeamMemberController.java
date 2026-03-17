package com.example.backend.collaboration.team.controller;

import com.example.backend.collaboration.team.dto.TeamMemberCreateRequest;
import com.example.backend.collaboration.team.dto.TeamMemberResponse;
import com.example.backend.collaboration.team.service.TeamMemberService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 팀 멤버 관리 API다.
 */
@RestController
@RequestMapping("/teams/{teamId}/members")
public class TeamMemberController {

    private final TeamMemberService teamMemberService;

    public TeamMemberController(TeamMemberService teamMemberService) {
        this.teamMemberService = teamMemberService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamMemberResponse addMember(
            @PathVariable Long teamId,
            @RequestBody TeamMemberCreateRequest request
    ) {
        return teamMemberService.addMember(teamId, request);
    }

    @GetMapping
    public List<TeamMemberResponse> findMembers(@PathVariable Long teamId) {
        return teamMemberService.findMembers(teamId);
    }
}
