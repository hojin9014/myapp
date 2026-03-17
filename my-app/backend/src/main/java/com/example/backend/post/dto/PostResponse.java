package com.example.backend.post.dto;

import com.example.backend.post.entity.Post;

import java.time.LocalDateTime;

/**
 * 게시글 API 응답 DTO다.
 * 엔티티를 그대로 외부에 노출하지 않고 필요한 값만 묶어서 반환한다.
 */
public record PostResponse(
        Long id,
        String title,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    /**
     * 엔티티 -> 응답 DTO 변환용 정적 팩토리 메서드다.
     * 서비스 계층에서 동일한 변환 코드가 반복되는 것을 줄여 준다.
     */
    public static PostResponse from(Post post) {
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getCreatedAt(),
                post.getUpdatedAt()
        );
    }
}
