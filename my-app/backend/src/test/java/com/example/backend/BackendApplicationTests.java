package com.example.backend;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * 가장 단순한 스모크 테스트다.
 * 현재는 애플리케이션 메인 클래스가 클래스패스에서 정상적으로 로드되는지만 확인한다.
 */
class BackendApplicationTests {

    @Test
    void mainClassLoads() {
        assertDoesNotThrow(() -> Class.forName("com.example.backend.BackendApplication"));
    }

}
