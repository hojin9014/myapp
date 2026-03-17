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

@Service
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;

    public PostService(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    @Transactional
    public PostResponse create(PostCreateRequest request) {
        validateRequest(request.title(), request.content());

        Post savedPost = postRepository.save(new Post(request.title().trim(), request.content().trim()));
        return PostResponse.from(savedPost);
    }

    public List<PostResponse> findAll() {
        return postRepository.findAll(Sort.by(Sort.Direction.DESC, "id")).stream()
                .map(PostResponse::from)
                .toList();
    }

    public PostResponse findById(Long id) {
        return PostResponse.from(getPost(id));
    }

    @Transactional
    public PostResponse update(Long id, PostUpdateRequest request) {
        validateRequest(request.title(), request.content());

        Post post = getPost(id);
        post.update(request.title().trim(), request.content().trim());

        return PostResponse.from(post);
    }

    @Transactional
    public void delete(Long id) {
        Post post = getPost(id);
        postRepository.delete(post);
    }

    private Post getPost(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new PostNotFoundException(id));
    }

    private void validateRequest(String title, String content) {
        if (!StringUtils.hasText(title)) {
            throw new IllegalArgumentException("제목은 비어 있을 수 없습니다.");
        }

        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("내용은 비어 있을 수 없습니다.");
        }
    }
}
