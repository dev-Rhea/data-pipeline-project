package com.project.log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 사용자 차원 테이블. Airflow DAG(populate_dim_user)가 적재한다.
 * 컬럼 구성은 dw_etl_pipeline.py 의 DDL과 일치해야 한다.
 */
@Entity
@Table(name = "dim_user")
@Getter
@NoArgsConstructor
public class DimUser {

    @Id
    @Column(name = "user_id", length = 50)
    private String userId;

    @Column(name = "first_seen_at")
    private Instant firstSeenAt;

    @Column(name = "ip_address_initial", length = 40)
    private String ipAddressInitial;

    @Column(name = "created_at", insertable = false, updatable = false,
        columnDefinition = "TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP")
    private Instant createdAt;
}
