package com.example.backend.collaboration.team.controller;

import com.example.backend.collaboration.exception.CollaborationExceptionHandler;
import com.example.backend.collaboration.team.dto.TeamCreateRequest;
import com.example.backend.collaboration.team.dto.TeamResponse;
import com.example.backend.collaboration.team.exception.TeamNotFoundException;
import com.example.backend.collaboration.team.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 팀 생성/조회 컨트롤러 테스트다.
 */
@ExtendWith(MockitoExtension.class)
class TeamControllerTest {

    @Mock
    private TeamService teamService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TeamController(teamService))
                .setControllerAdvice(new CollaborationExceptionHandler())
                .build();
    }

    @Test
    void createReturnsCreatedTeam() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 3, 17, 18, 30);
        TeamResponse response = new TeamResponse(10L, "Platform Team", "플랫폼 운영팀", 0, now, now);

        when(teamService.create(any(TeamCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Platform Team",
                                  "description": "플랫폼 운영팀"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Platform Team"))
                .andExpect(jsonPath("$.memberCount").value(0));
    }

    @Test
    void findAllReturnsTeams() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 3, 17, 18, 30);

        when(teamService.findAll()).thenReturn(List.of(
                new TeamResponse(10L, "Platform Team", "플랫폼 운영팀", 3, now, now),
                new TeamResponse(11L, "Design Team", "디자인 협업팀", 2, now, now)
        ));

        mockMvc.perform(get("/teams"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Platform Team"))
                .andExpect(jsonPath("$[1].memberCount").value(2));
    }

    @Test
    void findByIdReturns404WhenTeamMissing() throws Exception {
        when(teamService.findById(99L)).thenThrow(new TeamNotFoundException(99L));

        mockMvc.perform(get("/teams/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("팀을 찾을 수 없습니다. id=99"));
    }
}
