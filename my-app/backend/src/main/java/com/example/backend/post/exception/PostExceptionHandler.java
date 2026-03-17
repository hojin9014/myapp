package com.example.backend.post.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 게시글 관련 예외를 HTTP 응답 형태로 통일해서 내려주는 공통 처리기다.
 * 컨트롤러마다 try-catch를 반복하지 않기 위해 전역으로 분리했다.
 */
@RestControllerAdvice
public class PostExceptionHandler {

    /**
     * 게시글 미존재 예외는 404 Not Found로 변환한다.
     */
    @ExceptionHandler(PostNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handlePostNotFound(PostNotFoundException exception) {
        return buildResponse(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /**
     * 입력값이 잘못된 경우는 400 Bad Request로 변환한다.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    /**
     * 프론트엔드에서 처리하기 쉬운 공통 에러 응답 구조를 만든다.
     * status/message/timestamp 필드를 동일하게 유지해 일관성을 확보한다.
     */
    private ResponseEntity<Map<String, Object>> buildResponse(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(),
                "message", message,
                "timestamp", LocalDateTime.now()
        ));
    }
}
