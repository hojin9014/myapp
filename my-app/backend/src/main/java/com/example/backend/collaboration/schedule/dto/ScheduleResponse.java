package com.example.backend.collaboration.schedule.dto;

import com.example.backend.collaboration.schedule.entity.Schedule;

import java.time.LocalDateTime;

/**
 * 일정 응답 DTO다.
 */
public record ScheduleResponse(
        Long id,
        Long teamId,
        String title,
        String description,
        LocalDateTime startAt,
        LocalDateTime endAt,
        boolean allDay,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static ScheduleResponse from(Schedule schedule) {
        return new ScheduleResponse(
                schedule.getId(),
                schedule.getTeam().getId(),
                schedule.getTitle(),
                schedule.getDescription(),
                schedule.getStartAt(),
                schedule.getEndAt(),
                schedule.isAllDay(),
                schedule.getStatus().name(),
                schedule.getCreatedAt(),
                schedule.getUpdatedAt()
        );
    }
}
