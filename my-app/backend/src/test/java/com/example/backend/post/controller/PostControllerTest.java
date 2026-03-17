package com.example.backend.post.controller;

import com.example.backend.post.dto.PostCreateRequest;
import com.example.backend.post.dto.PostResponse;
import com.example.backend.post.dto.PostUpdateRequest;
import com.example.backend.post.exception.PostExceptionHandler;
import com.example.backend.post.exception.PostNotFoundException;
import com.example.backend.post.service.PostService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 컨트롤러 단위 테스트다.
 * 실제 서비스 구현 대신 Mock을 주입해서 HTTP 요청/응답 매핑이 올바른지 확인한다.
 */
@ExtendWith(MockitoExtension.class)
class PostControllerTest {

    /**
     * 컨트롤러가 서비스 계층을 올바르게 호출하는지만 보기 위해 Mock 객체를 사용한다.
     */
    @Mock
    private PostService postService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // Spring 전체 컨텍스트를 띄우지 않고도 컨트롤러와 예외 처리 흐름을 테스트할 수 있다.
        mockMvc = MockMvcBuilders.standaloneSetup(new PostController(postService))
                .setControllerAdvice(new PostExceptionHandler())
                .build();
    }

    @Test
    void createReturnsCreatedPost() throws Exception {
        // 생성 성공 시 201 상태 코드와 응답 JSON 구조가 맞는지 확인한다.
        LocalDateTime now = LocalDateTime.of(2026, 3, 17, 12, 0);
        PostResponse response = new PostResponse(1L, "제목", "내용", now, now);

        when(postService.create(any(PostCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "제목",
                                  "content": "내용"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("제목"))
                .andExpect(jsonPath("$.content").value("내용"));
    }

    @Test
    void findAllReturnsPosts() throws Exception {
        // 목록 조회가 배열 형태로 내려오고, 정렬된 응답을 그대로 반환하는지 확인한다.
        LocalDateTime now = LocalDateTime.of(2026, 3, 17, 12, 0);

        when(postService.findAll()).thenReturn(List.of(
                new PostResponse(2L, "둘째", "내용2", now, now),
                new PostResponse(1L, "첫째", "내용1", now, now)
        ));

        mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].title").value("둘째"))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        // 서비스에서 게시글 미존재 예외가 발생하면 404 응답으로 변환되는지 본다.
        when(postService.findById(99L)).thenThrow(new PostNotFoundException(99L));

        mockMvc.perform(get("/posts/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("게시글을 찾을 수 없습니다. id=99"));
    }

    @Test
    void updateReturnsUpdatedPost() throws Exception {
        // 수정 요청이 정상 처리되면 수정된 데이터가 응답 본문에 담기는지 확인한다.
        LocalDateTime createdAt = LocalDateTime.of(2026, 3, 17, 12, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 3, 17, 12, 30);
        PostResponse response = new PostResponse(1L, "수정 제목", "수정 내용", createdAt, updatedAt);

        when(postService.update(eq(1L), any(PostUpdateRequest.class))).thenReturn(response);

        mockMvc.perform(put("/posts/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "수정 제목",
                                  "content": "수정 내용"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("수정 제목"))
                .andExpect(jsonPath("$.content").value("수정 내용"));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        // 삭제는 응답 본문 없이 204만 내려오면 되므로 상태 코드 위주로 검증한다.
        doNothing().when(postService).delete(1L);

        mockMvc.perform(delete("/posts/1"))
                .andExpect(status().isNoContent());
    }
}
