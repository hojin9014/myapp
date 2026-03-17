package com.example.backend;

import com.example.backend.collaboration.schedule.controller.TeamScheduleController;
import com.example.backend.collaboration.schedule.repository.ScheduleRepository;
import com.example.backend.collaboration.team.controller.TeamController;
import com.example.backend.collaboration.team.controller.TeamMemberController;
import com.example.backend.collaboration.team.repository.TeamMemberRepository;
import com.example.backend.collaboration.team.repository.TeamRepository;
import com.example.backend.collaboration.user.controller.UserController;
import com.example.backend.collaboration.user.repository.UserRepository;
import com.example.backend.post.controller.PostController;
import com.example.backend.post.repository.PostRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 Spring Boot 컨텍스트를 띄워서 핵심 빈 배선과 테스트용 데이터소스 연결이 모두 살아있는지 확인한다.
 * 이 테스트가 실패하면 JPA, 컨트롤러 등록, 데이터소스 설정 중 하나가 깨진 것이다.
 */
@SpringBootTest
@ActiveProfiles("test")
class BackendApplicationTests {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoadsWithWebAndPersistenceBeans() {
        assertThat(applicationContext.getBean(PostController.class)).isNotNull();
        assertThat(applicationContext.getBean(UserController.class)).isNotNull();
        assertThat(applicationContext.getBean(TeamController.class)).isNotNull();
        assertThat(applicationContext.getBean(TeamMemberController.class)).isNotNull();
        assertThat(applicationContext.getBean(TeamScheduleController.class)).isNotNull();

        assertThat(applicationContext.getBean(PostRepository.class)).isNotNull();
        assertThat(applicationContext.getBean(UserRepository.class)).isNotNull();
        assertThat(applicationContext.getBean(TeamRepository.class)).isNotNull();
        assertThat(applicationContext.getBean(TeamMemberRepository.class)).isNotNull();
        assertThat(applicationContext.getBean(ScheduleRepository.class)).isNotNull();

        assertThat(dataSource).isNotNull();
        assertThat(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);
    }
}
