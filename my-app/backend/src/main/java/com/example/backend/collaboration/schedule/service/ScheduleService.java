package com.example.backend.collaboration.schedule.service;

import com.example.backend.collaboration.schedule.dto.ScheduleCreateRequest;
import com.example.backend.collaboration.schedule.dto.ScheduleResponse;
import com.example.backend.collaboration.schedule.dto.ScheduleUpdateRequest;
import com.example.backend.collaboration.schedule.entity.Schedule;
import com.example.backend.collaboration.schedule.entity.ScheduleStatus;
import com.example.backend.collaboration.schedule.exception.ScheduleNotFoundException;
import com.example.backend.collaboration.schedule.repository.ScheduleRepository;
import com.example.backend.collaboration.team.entity.Team;
import com.example.backend.collaboration.team.service.TeamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 팀 일정 생성/조회/수정/삭제 및 기간 조회 로직을 담당한다.
 */
@Service
@Transactional(readOnly = true)
public class ScheduleService {

    private static final int MAX_TITLE_LENGTH = 255;

    private final ScheduleRepository scheduleRepository;
    private final TeamService teamService;

    public ScheduleService(ScheduleRepository scheduleRepository, TeamService teamService) {
        this.scheduleRepository = scheduleRepository;
        this.teamService = teamService;
    }

    @Transactional
    public ScheduleResponse create(Long teamId, ScheduleCreateRequest request) {
        Team team = teamService.getTeam(teamId);
        validateRequest(request.title(), request.startAt(), request.endAt());

        Schedule savedSchedule = scheduleRepository.save(new Schedule(
                team,
                request.title().trim(),
                trimNullable(request.description()),
                request.startAt(),
                request.endAt(),
                Boolean.TRUE.equals(request.allDay()),
                request.status() == null ? ScheduleStatus.PLANNED : request.status()
        ));

        return ScheduleResponse.from(savedSchedule);
    }

    public List<ScheduleResponse> findAll(Long teamId, LocalDate from, LocalDate to) {
        teamService.getTeam(teamId);

        List<Schedule> schedules;
        if (from != null || to != null) {
            if (from == null || to == null) {
                throw new IllegalArgumentException("기간 조회 시 from과 to는 함께 전달해야 합니다.");
            }

            if (to.isBefore(from)) {
                throw new IllegalArgumentException("조회 종료일은 시작일보다 빠를 수 없습니다.");
            }

            LocalDateTime rangeStart = from.atStartOfDay();
            LocalDateTime rangeEnd = to.plusDays(1).atStartOfDay();

            schedules = scheduleRepository.findSchedulesInRange(teamId, rangeStart, rangeEnd);
        } else {
            schedules = scheduleRepository.findByTeamIdOrderByStartAtAscUpdatedAtDesc(teamId);
        }

        return schedules.stream()
                .map(ScheduleResponse::from)
                .toList();
    }

    public ScheduleResponse findById(Long teamId, Long scheduleId) {
        teamService.getTeam(teamId);
        return ScheduleResponse.from(getSchedule(teamId, scheduleId));
    }

    @Transactional
    public ScheduleResponse update(Long teamId, Long scheduleId, ScheduleUpdateRequest request) {
        teamService.getTeam(teamId);
        validateRequest(request.title(), request.startAt(), request.endAt());

        Schedule schedule = getSchedule(teamId, scheduleId);
        schedule.update(
                request.title().trim(),
                trimNullable(request.description()),
                request.startAt(),
                request.endAt(),
                Boolean.TRUE.equals(request.allDay()),
                request.status() == null ? ScheduleStatus.PLANNED : request.status()
        );

        return ScheduleResponse.from(schedule);
    }

    @Transactional
    public void delete(Long teamId, Long scheduleId) {
        teamService.getTeam(teamId);
        Schedule schedule = getSchedule(teamId, scheduleId);
        scheduleRepository.delete(schedule);
    }

    private Schedule getSchedule(Long teamId, Long scheduleId) {
        return scheduleRepository.findByIdAndTeamId(scheduleId, teamId)
                .orElseThrow(() -> new ScheduleNotFoundException(scheduleId));
    }

    private void validateRequest(String title, LocalDateTime startAt, LocalDateTime endAt) {
        if (!StringUtils.hasText(title)) {
            throw new IllegalArgumentException("일정 제목은 비어 있을 수 없습니다.");
        }

        if (title.trim().length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("일정 제목은 255자를 초과할 수 없습니다.");
        }

        if (startAt == null || endAt == null) {
            throw new IllegalArgumentException("시작일시와 종료일시는 모두 필요합니다.");
        }

        if (endAt.isBefore(startAt)) {
            throw new IllegalArgumentException("종료일시는 시작일시보다 빠를 수 없습니다.");
        }
    }

    private String trimNullable(String value) {
        return value == null ? null : value.trim();
    }
}
