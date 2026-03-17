package com.example.backend.collaboration.user.service;

import com.example.backend.collaboration.user.dto.UserCreateRequest;
import com.example.backend.collaboration.user.dto.UserResponse;
import com.example.backend.collaboration.user.entity.User;
import com.example.backend.collaboration.user.exception.UserNotFoundException;
import com.example.backend.collaboration.user.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 사용자 관련 비즈니스 로직을 담당한다.
 * 현재는 팀 협업을 위한 기본 사용자 등록/조회 기능까지만 제공한다.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_EMAIL_LENGTH = 255;

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserResponse create(UserCreateRequest request) {
        validateRequest(request.name(), request.email());

        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalStateException("이미 사용 중인 이메일입니다.");
        }

        User savedUser = userRepository.save(new User(request.name().trim(), normalizedEmail));
        return UserResponse.from(savedUser);
    }

    public List<UserResponse> findAll() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "name")).stream()
                .map(UserResponse::from)
                .toList();
    }

    public UserResponse findById(Long userId) {
        return UserResponse.from(getUser(userId));
    }

    /**
     * 다른 도메인 서비스에서 사용자 엔티티 참조가 필요할 때 재사용한다.
     */
    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private void validateRequest(String name, String email) {
        if (!StringUtils.hasText(name)) {
            throw new IllegalArgumentException("사용자 이름은 비어 있을 수 없습니다.");
        }

        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("사용자 이름은 100자를 초과할 수 없습니다.");
        }

        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("이메일은 비어 있을 수 없습니다.");
        }

        if (email.trim().length() > MAX_EMAIL_LENGTH) {
            throw new IllegalArgumentException("이메일은 255자를 초과할 수 없습니다.");
        }

        if (!email.contains("@")) {
            throw new IllegalArgumentException("이메일 형식이 올바르지 않습니다.");
        }
    }
}
