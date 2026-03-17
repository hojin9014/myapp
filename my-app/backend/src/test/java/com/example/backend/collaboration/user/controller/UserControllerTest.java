package com.example.backend.collaboration.user.controller;

import com.example.backend.collaboration.exception.CollaborationExceptionHandler;
import com.example.backend.collaboration.user.dto.UserCreateRequest;
import com.example.backend.collaboration.user.dto.UserResponse;
import com.example.backend.collaboration.user.service.UserService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 사용자 API가 JSON 요청/응답을 올바르게 처리하는지 확인하는 컨트롤러 테스트다.
 */
@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new CollaborationExceptionHandler())
                .build();
    }

    @Test
    void createReturnsCreatedUser() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 3, 17, 18, 0);
        UserResponse response = new UserResponse(1L, "Alice", "alice@team.com", now, now);

        when(userService.create(any(UserCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Alice",
                                  "email": "alice@team.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice@team.com"));
    }

    @Test
    void findAllReturnsUsers() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 3, 17, 18, 0);

        when(userService.findAll()).thenReturn(List.of(
                new UserResponse(1L, "Alice", "alice@team.com", now, now),
                new UserResponse(2L, "Bob", "bob@team.com", now, now)
        ));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Alice"))
                .andExpect(jsonPath("$[1].email").value("bob@team.com"));
    }
}
