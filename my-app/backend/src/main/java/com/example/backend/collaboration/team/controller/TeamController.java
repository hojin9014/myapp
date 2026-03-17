package com.example.backend.collaboration.team.controller;

import com.example.backend.collaboration.team.dto.TeamCreateRequest;
import com.example.backend.collaboration.team.dto.TeamResponse;
import com.example.backend.collaboration.team.dto.TeamUpdateRequest;
import com.example.backend.collaboration.team.service.TeamService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 팀 기본 API를 제공한다.
 */
@RestController
@RequestMapping("/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse create(@RequestBody TeamCreateRequest request) {
        return teamService.create(request);
    }

    @GetMapping
    public List<TeamResponse> findAll() {
        return teamService.findAll();
    }

    @GetMapping("/{teamId}")
    public TeamResponse findById(@PathVariable Long teamId) {
        return teamService.findById(teamId);
    }

    @PutMapping("/{teamId}")
    public TeamResponse update(@PathVariable Long teamId, @RequestBody TeamUpdateRequest request) {
        return teamService.update(teamId, request);
    }

    @DeleteMapping("/{teamId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long teamId) {
        teamService.delete(teamId);
    }
}
