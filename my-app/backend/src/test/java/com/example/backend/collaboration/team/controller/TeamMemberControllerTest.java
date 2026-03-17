package com.example.backend.collaboration.team.controller;

import com.example.backend.collaboration.exception.CollaborationExceptionHandler;
import com.example.backend.collaboration.team.dto.TeamMemberCreateRequest;
import com.example.backend.collaboration.team.dto.TeamMemberResponse;
import com.example.backend.collaboration.team.service.TeamMemberService;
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
 * 팀 멤버 등록/조회 컨트롤러 테스트다.
 */
@ExtendWith(MockitoExtension.class)
class TeamMemberControllerTest {

    @Mock
    private TeamMemberService teamMemberService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TeamMemberController(teamMemberService))
                .setControllerAdvice(new CollaborationExceptionHandler())
                .build();
    }

    @Test
    void addMemberReturnsCreatedMember() throws Exception {
        LocalDateTime joinedAt = LocalDateTime.of(2026, 3, 17, 19, 0);
        TeamMemberResponse response = new TeamMemberResponse(
                1L,
                7L,
                "Alice",
                "alice@team.com",
                "OWNER",
                joinedAt
        );

        when(teamMemberService.addMember(any(Long.class), any(TeamMemberCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/teams/10/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 7,
                                  "role": "OWNER"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.role").value("OWNER"));
    }

    @Test
    void findMembersReturnsMemberList() throws Exception {
        LocalDateTime joinedAt = LocalDateTime.of(2026, 3, 17, 19, 0);

        when(teamMemberService.findMembers(10L)).thenReturn(List.of(
                new TeamMemberResponse(1L, 7L, "Alice", "alice@team.com", "OWNER", joinedAt),
                new TeamMemberResponse(2L, 8L, "Bob", "bob@team.com", "MEMBER", joinedAt)
        ));

        mockMvc.perform(get("/teams/10/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userName").value("Alice"))
                .andExpect(jsonPath("$[1].role").value("MEMBER"));
    }
}
