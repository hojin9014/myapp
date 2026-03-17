package com.example.backend.post.dto;

/**
 * 게시글 생성 요청 본문을 받기 위한 DTO다.
 * JSON 요청의 title/content 필드를 그대로 매핑한다.
 */
public record PostCreateRequest(
        String title,
        String content
) {
}
