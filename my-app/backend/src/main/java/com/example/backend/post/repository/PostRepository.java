package com.example.backend.post.repository;

import com.example.backend.post.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;

/* 게시글 엔티티에 대한 DB 접근을 담당하는 Repository */
public interface PostRepository extends JpaRepository<Post, Long> {
}