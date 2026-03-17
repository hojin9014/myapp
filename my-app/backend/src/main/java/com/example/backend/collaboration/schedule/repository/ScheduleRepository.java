package com.example.backend.collaboration.schedule.repository;

import com.example.backend.collaboration.schedule.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 일정 데이터 접근 계층이다.
 */
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    List<Schedule> findByTeamIdOrderByStartAtAscUpdatedAtDesc(Long teamId);

    Optional<Schedule> findByIdAndTeamId(Long scheduleId, Long teamId);

    @Query("""
            select s
            from Schedule s
            where s.team.id = :teamId
              and s.startAt < :rangeEnd
              and s.endAt >= :rangeStart
            order by s.startAt asc, s.updatedAt desc
            """)
    List<Schedule> findSchedulesInRange(
            @Param("teamId") Long teamId,
            @Param("rangeStart") LocalDateTime rangeStart,
            @Param("rangeEnd") LocalDateTime rangeEnd
    );

    void deleteByTeamId(Long teamId);
}
