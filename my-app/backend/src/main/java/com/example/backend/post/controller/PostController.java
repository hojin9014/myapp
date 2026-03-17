package com.example.backend.post.controller;

import com.example.backend.post.dto.PostCreateRequest;
import com.example.backend.post.dto.PostResponse;
import com.example.backend.post.dto.PostUpdateRequest;
import com.example.backend.post.service.PostService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 게시글 REST API 진입점이다.
 * HTTP 메서드와 URL을 서비스 계층 호출로 연결하는 역할만 담당한다.
 */
@RestController
@RequestMapping("/posts")
public class PostController {

    /**
     * 실제 게시글 처리 로직은 서비스 계층에 위임한다.
     */
    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    /**
     * 게시글 생성 API.
     * 성공 시 201 Created를 반환해서 리소스 생성 요청임을 명확히 표현한다.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse create(@RequestBody PostCreateRequest request) {
        return postService.create(request);
    }

    /**
     * 게시글 목록 조회 API.
     */
    @GetMapping
    public List<PostResponse> findAll() {
        return postService.findAll();
    }

    /**
     * 게시글 상세 조회 API.
     */
    @GetMapping("/{id}")
    public PostResponse findById(@PathVariable Long id) {
        return postService.findById(id);
    }

    /**
     * 게시글 수정 API.
     */
    @PutMapping("/{id}")
    public PostResponse update(@PathVariable Long id, @RequestBody PostUpdateRequest request) {
        return postService.update(id, request);
    }

    /**
     * 게시글 삭제 API.
     * 성공 시 별도 본문 없이 204 No Content를 반환한다.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        postService.delete(id);
    }
}
