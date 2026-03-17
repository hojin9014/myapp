package com.example.backend.collaboration.team.exception;

/**
 * 요청한 팀이 존재하지 않을 때 발생한다.
 */
public class TeamNotFoundException extends RuntimeException {

    public TeamNotFoundException(Long teamId) {
        super("팀을 찾을 수 없습니다. id=" + teamId);
    }
}
