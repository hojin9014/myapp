package com.example.backend.post.dto;

/**
 * 게시글 수정 요청 본문을 받기 위한 DTO다.
 * 생성과 구조는 같지만, 역할을 명확히 구분하기 위해 별도 타입으로 나눴다.
 */
public record PostUpdateRequest(
        String title,
        String content
) {
}
