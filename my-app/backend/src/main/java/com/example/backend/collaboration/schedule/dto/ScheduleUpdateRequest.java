package com.example.backend.collaboration.schedule.dto;

import com.example.backend.collaboration.schedule.entity.ScheduleStatus;

import java.time.LocalDateTime;

/**
 * 일정 수정 요청 DTO다.
 */
public record ScheduleUpdateRequest(
        String title,
        String description,
        LocalDateTime startAt,
        LocalDateTime endAt,
        Boolean allDay,
        ScheduleStatus status
) {
}
