package com.project.log.repository;

import com.project.log.entity.RawLog;
import java.util.Collection;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RawLogRepository extends JpaRepository<RawLog, Long> {

    /** 이미 적재된 eventId를 조회한다. Kafka 재전송 시 중복 적재를 막는 데 사용한다. */
    @Query("SELECT r.eventId FROM RawLog r WHERE r.eventId IN :eventIds")
    Set<String> findExistingEventIds(@Param("eventIds") Collection<String> eventIds);
}
