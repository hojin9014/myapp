package com.example.backend.post.service;

import com.example.backend.post.dto.PostCreateRequest;
import com.example.backend.post.dto.PostResponse;
import com.example.backend.post.dto.PostUpdateRequest;
import com.example.backend.post.entity.Post;
import com.example.backend.post.exception.PostNotFoundException;
import com.example.backend.post.repository.PostRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 게시글 관련 비즈니스 로직을 담당하는 서비스 계층이다.
 * 컨트롤러는 HTTP 요청/응답에 집중하고, 실제 데이터 처리 규칙은 이 클래스에 모아 둔다.
 */
@Service
@Transactional(readOnly = true)
public class PostService {

    private static final int MAX_TITLE_LENGTH = 255;

    /**
     * Spring Data JPA가 제공하는 기본 CRUD 기능을 이용해 게시글을 저장/조회한다.
     */
    private final PostRepository postRepository;

    public PostService(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    /**
     * 새 게시글을 생성한다.
     * 요청값이 비어 있지 않은지 먼저 검증한 뒤, 엔티티를 생성해서 저장하고
     * 프론트엔드에서 바로 사용할 수 있는 응답 DTO 형태로 변환해 반환한다.
     */
    @Transactional
    public PostResponse create(PostCreateRequest request) {
        validateRequest(request.title(), request.content());

        Post savedPost = postRepository.save(new Post(request.title().trim(), request.content().trim()));
        return PostResponse.from(savedPost);
    }

    /**
     * 게시글 목록을 조회한다.
     * 최근 수정된 글이 먼저 보이도록 updatedAt 내림차순으로 정렬한다.
     */
    public List<PostResponse> findAll() {
        return postRepository.findAll(Sort.by(Sort.Direction.DESC, "updatedAt", "id")).stream()
                .map(PostResponse::from)
                .toList();
    }

    /**
     * 단건 조회용 메서드다.
     * 존재하지 않는 id 요청은 공통 예외 흐름으로 보내기 위해 getPost()를 재사용한다.
     */
    public PostResponse findById(Long id) {
        return PostResponse.from(getPost(id));
    }

    /**
     * 기존 게시글을 수정한다.
     * JPA의 변경 감지(dirty checking)를 활용하므로, 엔티티를 조회한 뒤 값을 바꾸기만 해도
     * 트랜잭션 종료 시점에 update 쿼리가 반영된다.
     */
    @Transactional
    public PostResponse update(Long id, PostUpdateRequest request) {
        validateRequest(request.title(), request.content());

        Post post = getPost(id);
        post.update(request.title().trim(), request.content().trim());

        return PostResponse.from(post);
    }

    /**
     * 게시글 삭제 로직이다.
     * 없는 글을 삭제하려 할 때도 동일하게 404 흐름을 타도록 먼저 조회 후 삭제한다.
     */
    @Transactional
    public void delete(Long id) {
        Post post = getPost(id);
        postRepository.delete(post);
    }

    /**
     * 게시글 조회 공통 메서드다.
     * 서비스 내부에서 id 기반 조회가 여러 번 필요하므로 중복을 줄이기 위해 분리했다.
     */
    private Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    /**
     * 현재 도메인 규칙상 제목과 내용은 공백일 수 없으므로 서버에서도 한 번 더 확인한다.
     * 프론트 검증만 믿지 않고 백엔드에서 최종 방어선을 두는 목적이다.
     */
    private void validateRequest(String title, String content) {
        if (!StringUtils.hasText(title)) {
            throw new IllegalArgumentException("제목은 비어 있을 수 없습니다.");
        }

        if (title.trim().length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("제목은 255자를 초과할 수 없습니다.");
        }

        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("내용은 비어 있을 수 없습니다.");
        }
    }
}
