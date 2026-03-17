package com.example.backend.collaboration.exception;

import com.example.backend.collaboration.schedule.exception.ScheduleNotFoundException;
import com.example.backend.collaboration.team.exception.TeamNotFoundException;
import com.example.backend.collaboration.user.exception.UserNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 협업 도메인 전용 예외를 HTTP 응답 형태로 통일해 주는 공통 처리기다.
 */
@RestControllerAdvice
public class CollaborationExceptionHandler {

    @ExceptionHandler({
            TeamNotFoundException.class,
            UserNotFoundException.class,
            ScheduleNotFoundException.class
    })
    public ResponseEntity<Map<String, Object>> handleNotFound(RuntimeException exception) {
        return buildResponse(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleBadRequest(IllegalArgumentException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleConflict(IllegalStateException exception) {
        return buildResponse(HttpStatus.CONFLICT, exception.getMessage());
    }

    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(),
                "message", message,
                "timestamp", LocalDateTime.now()
        ));
    }
}
