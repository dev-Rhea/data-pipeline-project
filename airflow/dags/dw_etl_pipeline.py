from airflow.models.dag import DAG
from airflow.providers.postgres.operators.postgres import PostgresOperator
from datetime import datetime
from airflow.utils.dates import days_ago

with DAG(
    dag_id="data_pipeline_dw_etl",
    start_date=days_ago(1),
    schedule="@daily",
    catchup=False,
    tags=["etl", "postgres", "dw"],
    default_args={
        "owner": "airflow",
        "email_on_failure": False,
        "email_on_retry": False,
        "retries": 1,
    }
) as dag:

    # 1. DW 테이블 생성 (IDEMPOTENT: IF NOT EXISTS)
    create_dim_tables = PostgresOperator(
        task_id="create_dimension_tables",
        postgres_conn_id="data_warehouse_conn",
        sql="""
            -- 사용자 차원 테이블 (DIMENSION)
            CREATE TABLE IF NOT EXISTS dim_user (
                user_id VARCHAR(50) PRIMARY KEY,
                first_seen_at TIMESTAMP WITHOUT TIME ZONE,
                ip_address_initial VARCHAR(40),
                created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
            );

            -- 사용자 활동 팩트 테이블 (FACT)
            CREATE TABLE IF NOT EXISTS fact_user_activity (
                event_id VARCHAR(100) PRIMARY KEY,
                user_id VARCHAR(50) NOT NULL REFERENCES dim_user(user_id),
                event_type VARCHAR(50) NOT NULL,
                page_url TEXT,
                event_time TIMESTAMP WITHOUT TIME ZONE,
                load_time TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
            );
        """
    )

    # Landing Zone (raw_log)에서 새로운 사용자 정보를 추출하여 DIM_USER에 적재
    populate_dim_user = PostgresOperator(
        task_id="populate_dim_user",
        postgres_conn_id="data_warehouse_conn",
        sql="""
            INSERT INTO dim_user (user_id, first_seen_at, ip_address_initial)
            SELECT
                rl.user_id,
                MIN(rl.event_timestamp) AS first_seen_at,
                MIN(rl.ip_address) AS ip_address_initial
            FROM raw_log rl
            GROUP BY rl.user_id
            ON CONFLICT (user_id) DO NOTHING;
        """
    )

    # Landing Zone (raw_log)의 모든 이벤트 데이터를 FACT 테이블로 적재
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
            -- 중복 적재 방지를 위해 FACT 테이블에 없는 이벤트만 삽입
            LEFT JOIN fact_user_activity fa ON rl.event_id = fa.event_id
            WHERE fa.event_id IS NULL;
        """
    )

    # 4. Landing Zone 데이터 정리 (선택 사항: 데이터 보존 기간에 따라)
    cleanup_raw_log = PostgresOperator(
        task_id="cleanup_raw_log",
        postgres_conn_id="data_warehouse_conn",
        sql="DELETE FROM raw_log WHERE event_timestamp < NOW() - INTERVAL '7 day';",
        trigger_rule="all_done"
    )

    create_dim_tables >> populate_dim_user >> populate_fact_user_activity >> cleanup_raw_log