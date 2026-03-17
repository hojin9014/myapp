package com.example.backend.post.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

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

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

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
        this.updatedAt = LocalDateTime.now();
    }
}


