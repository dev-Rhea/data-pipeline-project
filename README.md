# data-pipeline-project

사용자 행동 로그를 **수집 → 적재 → 정제 → 분석 → 시각화**까지 흘려보내는 엔드투엔드 데이터 파이프라인.

```
Producer ──▶ Kafka (raw-user-log, 3 partitions) ──▶ Consumer ──▶ raw_log   (Ingestion, 실시간)
                                                                   │
                                                                   ▼
                                                     Airflow DAG (@daily)   (Processing, T+1)
                                                                   │
                                                     dim_user + fact_user_activity
                                                                   │
                                                                   ▼
                                                     Analytics API ──▶ Dashboard (Serving)
```

## 구성

| 모듈 / 서비스 | 포트 | 역할 |
|---|---|---|
| `log-common` | — | 서비스 간 공유 이벤트 모델 (`LogEvent`, `EventType`) |
| `log-producer` | 8081 | 행동 로그 시뮬레이터(초당 20건) + 외부 로그 수신 `POST /api/v1/log/event` |
| `log-consumer` | 8082 | Kafka 배치 구독 → `raw_log` 적재, 분석 API `/api/v2/metrics/*` |
| `postgres` | 5432 | Landing Zone(`raw_log`) + DW(`dim_user`, `fact_user_activity`) |
| `kafka` / `zookeeper` | 9092 / 2181 | 메시지 브로커 |
| `postgres-airflow` | — | Airflow 메타데이터 DB |
| `airflow-init` | — | 메타 DB 초기화·관리자 계정 생성 후 종료되는 1회성 컨테이너 |
| `airflow-webserver` | 8080 | DAG 관리 (admin / admin) |
| `airflow-scheduler` | — | `data_pipeline_dw_etl` DAG 실행 |

Compose 서비스는 9개이며, `airflow-init`을 제외한 8개가 상시 실행된다.

스택: Java 17, Spring Boot 3.2, Spring Kafka, Spring Data JPA, Python / Airflow 2.8, PostgreSQL 15, Docker Compose, Tailwind CSS.

## 실행

```bash
docker compose up --build
```

- DAG가 쓰는 `data_warehouse_conn`은 `AIRFLOW_CONN_DATA_WAREHOUSE_CONN` 환경변수로 주입된다.
- 대시보드: `python3 -m http.server 8000` 후 `http://localhost:8000/analytics-dashboard.html`
- 호스트의 5432 포트를 다른 PostgreSQL이 쓰고 있다면 `postgres`의 포트 매핑을 바꿔서 띄운다.

## 설계 메모

- **토픽 파티션** — `raw-user-log`는 `log-producer`의 `KafkaTopicConfig`가 파티션 3개로 생성한다. 컨슈머 `concurrency=3`과 맞추기 위해서다. 브로커 자동 생성에 맡기면 파티션이 1개가 되어 3개 스레드 중 1개만 데이터를 받는다. 컨슈머가 먼저 구독해 자동 생성되는 경우를 대비해 브로커 기본값(`KAFKA_NUM_PARTITIONS`)도 3으로 둔다. 파티션 키는 `userId`라 같은 사용자의 이벤트 순서는 유지된다.
- **멱등 적재** — Kafka는 at-least-once이므로 `eventId` 기준으로 배치 내 중복과 기존 적재분을 걸러낸다. 저장 실패는 예외로 전파해 오프셋이 커밋되지 않게 한다.
- **dim_user (SCD Type 0)** — 최초 접속 시각과 IP는 사용자의 첫 이벤트에서 가져오고(`DISTINCT ON ... ORDER BY event_timestamp, event_id`), 이후에는 바뀌지 않는다(`ON CONFLICT DO NOTHING`).
- **Landing Zone 정리** — 7일이 지난 `raw_log` 중 팩트 테이블에 적재된 행만 삭제한다.
- **CORS** — `WebConfig`(`WebMvcConfigurer`) 한 곳에서 전역으로 관리한다.

## 검증 기록 (2026-11-22)

`docker compose up --build`로 전체 스택을 띄우고, 시뮬레이터가 약 6분간 만든 데이터로 확인했다. 결과 수치는 실행 시간에 따라 달라진다.

| 항목 | 방법 | 결과 |
|---|---|---|
| 토픽 파티션 | `kafka-topics.sh --describe --topic raw-user-log` | `PartitionCount: 3` |
| 컨슈머 병렬 소비 | 컨슈머 로그의 스레드별 `Ingested` 배치 수 | `#0-0` 710 / `#0-1` 716 / `#0-2` 745 — 3개 스레드 모두 수신 |
| DAG 실행 | `airflow dags test data_pipeline_dw_etl` | 4개 태스크 모두 `success` |
| DW 적재 | 행 수 | `raw_log` 6,780 → `dim_user` 200 / `fact_user_activity` 6,780 |
| 최초 IP 정확성 | `dim_user`와 사용자별 첫 이벤트(시각·IP) 대조 | 불일치 0 / 200 (이전 `MIN(ip_address)` 방식이었다면 195명이 달랐음) |
| ETL 재실행 멱등성 | DAG 2회차 실행 후 행 수 | `dim_user` 200 / `fact_user_activity` 6,780 그대로 |
| `/daily-activity` | `curl` | `{"activityDate":"2026-11-22","dailyActiveUsers":200,"totalEvents":6780}` |
| `/conversion-rate` | `curl` | `{"totalUsersInCohort":200,"convertedUsers":188,"conversionRate":94.0}` ※ |
| 외부 로그 수신 + 중복 방지 | 같은 `eventId`로 `POST /api/v1/log/event` 3회 | `202` ×3, `raw_log` 1건, 제약 위반 0건 |
| CORS preflight | `OPTIONS` + `Origin: http://localhost:8000` | `200`, `Access-Control-Allow-Origin: *` |

※ 사용자 풀 200명이 6분 동안 반복 접속해 모두 같은 날 코호트에 속하고, 구매 확률 8%가 누적되어 전환율이 높게 나온다. 시뮬레이션 데이터의 특성이며 실제 서비스 지표가 아니다.
