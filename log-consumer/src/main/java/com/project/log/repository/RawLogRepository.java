package com.project.log.repository;

import com.project.log.entity.RawLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RawLogRepository extends JpaRepository<RawLog, Long> {

}
