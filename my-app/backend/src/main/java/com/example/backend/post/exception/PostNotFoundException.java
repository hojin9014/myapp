package com.example.backend.post.exception;

/**
 * 요청한 게시글이 존재하지 않을 때 사용하는 도메인 예외다.
 * 컨트롤러 어드바이스에서 이 예외를 받아 404 응답으로 바꿔 준다.
 */
public class PostNotFoundException extends RuntimeException {

    public PostNotFoundException(Long id) {
        super("게시글을 찾을 수 없습니다. id=" + id);
    }
}
