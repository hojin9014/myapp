package com.example.backend.collaboration.schedule.controller;

import com.example.backend.collaboration.exception.CollaborationExceptionHandler;
import com.example.backend.collaboration.schedule.dto.ScheduleCreateRequest;
import com.example.backend.collaboration.schedule.dto.ScheduleResponse;
import com.example.backend.collaboration.schedule.dto.ScheduleUpdateRequest;
import com.example.backend.collaboration.schedule.exception.ScheduleNotFoundException;
import com.example.backend.collaboration.schedule.service.ScheduleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 팀 일정 CRUD 및 기간 조회 컨트롤러 테스트다.
 */
@ExtendWith(MockitoExtension.class)
class TeamScheduleControllerTest {

    @Mock
    private ScheduleService scheduleService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TeamScheduleController(scheduleService))
                .setControllerAdvice(new CollaborationExceptionHandler())
                .build();
    }

    @Test
    void createReturnsCreatedSchedule() throws Exception {
        LocalDateTime startAt = LocalDateTime.of(2026, 3, 18, 10, 0);
        LocalDateTime endAt = LocalDateTime.of(2026, 3, 18, 11, 0);
        ScheduleResponse response = new ScheduleResponse(
                100L,
                10L,
                "주간 스탠드업",
                "팀 진행상황 공유",
                startAt,
                endAt,
                false,
                "PLANNED",
                startAt.minusDays(1),
                startAt.minusDays(1)
        );

        when(scheduleService.create(eq(10L), any(ScheduleCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/teams/10/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "주간 스탠드업",
                                  "description": "팀 진행상황 공유",
                                  "startAt": "2026-03-18T10:00:00",
                                  "endAt": "2026-03-18T11:00:00",
                                  "allDay": false,
                                  "status": "PLANNED"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.teamId").value(10))
                .andExpect(jsonPath("$.title").value("주간 스탠드업"));
    }

    @Test
    void findAllReturnsSchedules() throws Exception {
        LocalDateTime startAt = LocalDateTime.of(2026, 3, 18, 10, 0);
        LocalDateTime endAt = LocalDateTime.of(2026, 3, 18, 11, 0);

        when(scheduleService.findAll(eq(10L), any(LocalDate.class), any(LocalDate.class))).thenReturn(List.of(
                new ScheduleResponse(100L, 10L, "주간 스탠드업", "팀 진행상황 공유", startAt, endAt, false, "PLANNED", startAt, startAt),
                new ScheduleResponse(101L, 10L, "디자인 리뷰", "배포 전 검토", startAt.plusDays(1), endAt.plusDays(1), false, "IN_PROGRESS", startAt, startAt)
        ));

        mockMvc.perform(get("/teams/10/schedules")
                        .param("from", "2026-03-18")
                        .param("to", "2026-03-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("주간 스탠드업"))
                .andExpect(jsonPath("$[1].status").value("IN_PROGRESS"));
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        when(scheduleService.findById(10L, 999L)).thenThrow(new ScheduleNotFoundException(999L));

        mockMvc.perform(get("/teams/10/schedules/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("일정을 찾을 수 없습니다. id=999"));
    }

    @Test
    void updateReturnsUpdatedSchedule() throws Exception {
        LocalDateTime startAt = LocalDateTime.of(2026, 3, 18, 10, 0);
        LocalDateTime endAt = LocalDateTime.of(2026, 3, 18, 11, 30);
        ScheduleResponse response = new ScheduleResponse(
                100L,
                10L,
                "주간 스탠드업",
                "업데이트된 설명",
                startAt,
                endAt,
                false,
                "IN_PROGRESS",
                startAt.minusDays(1),
                startAt
        );

        when(scheduleService.update(eq(10L), eq(100L), any(ScheduleUpdateRequest.class))).thenReturn(response);

        mockMvc.perform(put("/teams/10/schedules/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "주간 스탠드업",
                                  "description": "업데이트된 설명",
                                  "startAt": "2026-03-18T10:00:00",
                                  "endAt": "2026-03-18T11:30:00",
                                  "allDay": false,
                                  "status": "IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.description").value("업데이트된 설명"));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        doNothing().when(scheduleService).delete(10L, 100L);

        mockMvc.perform(delete("/teams/10/schedules/100"))
                .andExpect(status().isNoContent());
    }
}
