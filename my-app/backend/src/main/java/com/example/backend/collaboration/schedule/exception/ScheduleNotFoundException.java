package com.example.backend.collaboration.schedule.exception;

/**
 * 요청한 일정이 존재하지 않을 때 발생한다.
 */
public class ScheduleNotFoundException extends RuntimeException {

    public ScheduleNotFoundException(Long scheduleId) {
        super("일정을 찾을 수 없습니다. id=" + scheduleId);
    }
}
