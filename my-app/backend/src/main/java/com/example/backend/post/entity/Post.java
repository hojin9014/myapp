package com.example.backend.post.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * 게시글 테이블(posts)에 매핑되는 JPA 엔티티다.
 * DB에 실제로 저장되는 게시글 데이터 구조를 표현한다.
 */
@Entity
@Table(name = "posts")
public class Post {

    //게시글 ID
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    //게시글 제목
    @Column(nullable = false,length = 255)
    private String title;

    //게시글 내용
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    //생성일시
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    //수정일시
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // 기본 생성자
    public Post(){

    }

    public Post(String title, String content){
        this.title = title;
        this.content = content;
    }

    /**
     * insert 직전에 실행된다.
     * 처음 저장되는 시점의 생성일/수정일을 동일한 값으로 맞춘다.
     */
    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    /**
     * update 직전에 실행된다.
     * 엔티티가 수정될 때마다 최종 수정 시각을 자동으로 갱신한다.
     */
    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    /* 게시글 ID를 반환하는 getter */
    public Long getId() {
        return id;
    }

    /* 게시글 제목을 반환하는 getter */
    public String getTitle() {
        return title;
    }

    /* 게시글 제목을 설정하는 setter */
    public void setTitle(String title) {
        this.title = title;
    }

    /* 게시글 내용을 반환하는 getter */
    public String getContent() {
        return content;
    }

    /* 게시글 내용을 설정하는 setter */
    public void setContent(String content) {
        this.content = content;
    }

    /* 생성일시를 반환하는 getter */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /* 수정일시를 반환하는 getter */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /* 게시글 수정 시 제목, 내용을 변경하고 수정일시를 갱신하는 메서드 */
    public void update(String title, String content) {
        this.title = title;
        this.content = content;
        // 응답 직전에 최신 수정 시각이 보이도록 메모리 상 값도 즉시 갱신한다.
        this.updatedAt = LocalDateTime.now();
    }
}


