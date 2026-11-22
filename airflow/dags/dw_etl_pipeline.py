from datetime import datetime, timedelta

from airflow.models.dag import DAG
from airflow.providers.postgres.operators.postgres import PostgresOperator

with DAG(
    dag_id="data_pipeline_dw_etl",
    start_date=datetime(2026, 1, 1),
    schedule="@daily",
    catchup=False,
    tags=["etl", "postgres", "dw"],
    default_args={
        "owner": "airflow",
        "email_on_failure": False,
        "email_on_retry": False,
        "retries": 1,
        "retry_delay": timedelta(minutes=1),
    },
) as dag:

    # 1. DW 테이블 생성 (IDEMPOTENT: IF NOT EXISTS)
    #    타임스탬프는 TIMESTAMPTZ 로 둔다. log-consumer 의 JPA 엔티티가 Instant 를
    #    사용하므로 두 쪽의 DDL 이 어긋나지 않아야 한다.
    create_dim_tables = PostgresOperator(
        task_id="create_dimension_tables",
        postgres_conn_id="data_warehouse_conn",
        sql="""
            -- 사용자 차원 테이블 (DIMENSION)
            CREATE TABLE IF NOT EXISTS dim_user (
                user_id VARCHAR(50) PRIMARY KEY,
                first_seen_at TIMESTAMPTZ,
                ip_address_initial VARCHAR(40),
                created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
            );

            -- 사용자 활동 팩트 테이블 (FACT)
            CREATE TABLE IF NOT EXISTS fact_user_activity (
                event_id VARCHAR(100) PRIMARY KEY,
                user_id VARCHAR(50) NOT NULL,
                event_type VARCHAR(50) NOT NULL,
                page_url TEXT,
                event_time TIMESTAMPTZ,
                load_time TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
            );

            CREATE INDEX IF NOT EXISTS idx_fact_user_activity_user
                ON fact_user_activity (user_id);
            CREATE INDEX IF NOT EXISTS idx_fact_user_activity_event_time
                ON fact_user_activity (event_time);
        """,
    )

    # 2. Landing Zone(raw_log)에서 신규 사용자를 추출해 DIM_USER 에 적재.
    #    SCD Type 0: 최초 접속 정보는 한 번 정해지면 바뀌지 않으므로 충돌 시 무시한다.
    #    최초 IP 는 MIN(ip_address)(문자열 최솟값)가 아니라 사용자의 첫 이벤트에서 가져온다.
    #    같은 시각의 이벤트가 여럿이면 event_id 로 순서를 고정해 결과가 실행마다 같게 한다.
    populate_dim_user = PostgresOperator(
        task_id="populate_dim_user",
        postgres_conn_id="data_warehouse_conn",
        sql="""
            INSERT INTO dim_user (user_id, first_seen_at, ip_address_initial)
            SELECT DISTINCT ON (rl.user_id)
                rl.user_id,
                rl.event_timestamp AS first_seen_at,
                rl.ip_address AS ip_address_initial
            FROM raw_log rl
            ORDER BY rl.user_id, rl.event_timestamp, rl.event_id
            ON CONFLICT (user_id) DO NOTHING;
        """,
    )

    # 3. raw_log 의 이벤트를 FACT 에 적재. 이미 적재된 event_id 는 건너뛴다.
    #    dim_user 에 없는 사용자의 이벤트는 다음 실행에서 다시 시도된다.
    populate_fact_user_activity = PostgresOperator(
        task_id="populate_fact_activity",
        postgres_conn_id="data_warehouse_conn",
        sql="""
            INSERT INTO fact_user_activity (event_id, user_id, event_type, page_url, event_time)
            SELECT
                rl.event_id,
                rl.user_id,
                rl.event_type,
                rl.page_url,
                rl.event_timestamp
            FROM raw_log rl
            JOIN dim_user du ON du.user_id = rl.user_id
            ON CONFLICT (event_id) DO NOTHING;
        """,
    )

    # 4. Landing Zone 정리. FACT 에 적재된 것만 삭제해 유실을 막는다.
    cleanup_raw_log = PostgresOperator(
        task_id="cleanup_raw_log",
        postgres_conn_id="data_warehouse_conn",
        sql="""
            DELETE FROM raw_log rl
            WHERE rl.event_timestamp < NOW() - INTERVAL '7 day'
              AND EXISTS (
                  SELECT 1 FROM fact_user_activity fua WHERE fua.event_id = rl.event_id
              );
        """,
    )

    create_dim_tables >> populate_dim_user >> populate_fact_user_activity >> cleanup_raw_log
