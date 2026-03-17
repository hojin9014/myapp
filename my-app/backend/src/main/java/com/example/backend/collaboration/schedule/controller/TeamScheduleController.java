package com.example.backend.collaboration.schedule.controller;

import com.example.backend.collaboration.schedule.dto.ScheduleCreateRequest;
import com.example.backend.collaboration.schedule.dto.ScheduleResponse;
import com.example.backend.collaboration.schedule.dto.ScheduleUpdateRequest;
import com.example.backend.collaboration.schedule.service.ScheduleService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 팀 단위 일정 관리 API다.
 * 일정은 반드시 팀에 속하므로 URL도 팀 기준 중첩 구조를 사용한다.
 */
@RestController
@RequestMapping("/teams/{teamId}/schedules")
public class TeamScheduleController {

    private final ScheduleService scheduleService;

    public TeamScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponse create(
            @PathVariable Long teamId,
            @RequestBody ScheduleCreateRequest request
    ) {
        return scheduleService.create(teamId, request);
    }

    @GetMapping
    public List<ScheduleResponse> findAll(
            @PathVariable Long teamId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return scheduleService.findAll(teamId, from, to);
    }

    @GetMapping("/{scheduleId}")
    public ScheduleResponse findById(
            @PathVariable Long teamId,
            @PathVariable Long scheduleId
    ) {
        return scheduleService.findById(teamId, scheduleId);
    }

    @PutMapping("/{scheduleId}")
    public ScheduleResponse update(
            @PathVariable Long teamId,
            @PathVariable Long scheduleId,
            @RequestBody ScheduleUpdateRequest request
    ) {
        return scheduleService.update(teamId, scheduleId, request);
    }

    @DeleteMapping("/{scheduleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long teamId,
            @PathVariable Long scheduleId
    ) {
        scheduleService.delete(teamId, scheduleId);
    }
}
