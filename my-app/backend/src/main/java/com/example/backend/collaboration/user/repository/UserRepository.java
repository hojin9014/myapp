package com.example.backend.collaboration.user.repository;

import com.example.backend.collaboration.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 사용자 데이터 접근 계층이다.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);
}
