from airflow.models.dag import DAG
from airflow.providers.postgres.operators.postgres import PostgresOperator
from datetime import datetime
from airflow.utils.dates import days_ago

with DAG(
    dag_id="data_pipeline_etl",
    start_date=days_ago(1),
    schedule="@daily",
    catchup=False,
    tag=["etl", "postgres", "dw"],
    default_args={
        "owner": "airflow",
        "email_on_failure": False,
        "email_on_retry": False,
        "retries": 1,
    },
) as dag:

    create_dim_tables = PostgresOperator(
      task_id="create_dimension_tables",
      postgres_conn_id="data_warehouse_conn",
      sql="""
        CREATE TABLE IF NOT EXISTS dim_user (
          user_id VARCHAR(50) PRIMARY KEY,
          first_seen_at TIMESTAMP WITHOUT TIME ZONE,
          ip_address_initial VARCHAR(40),
          created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
        );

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

    populate_dim_user = PostgresOperator(
      task_id="populate_dim_user",
      postgres_conn_id="data_warehouse_conn",
      sql="""
        INSERT INTO dim_user (user_id, first_seen_at, ip_address_initial)
        SELECT
            rl.user_id,
            MIN(rl.timestamp) AS first_seen_at,
            FIRST_VALUE(rl.ip_address) OVER (PARTITION BY rl.user_id ORDER BY rl.timestamp ASC) AS ip_address_initial
        FROM raw_log rl
                    -- 이미 존재하는 user_id는 제외하고 새로운 사용자만 삽입
        LEFT JOIN dim_user du ON rl.user_id = du.user_id
        WHERE du.user_id IS NULL
        GROUP BY rl.user_id
        ON CONFLICT (user_id) DO NOTHING;
      """
    )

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
                rl.timestamp
            FROM raw_log rl
            LEFT JOIN fact_user_activity fa ON rl.event_id = fa.event_id
            WHERE fa.event_id IS NULL;
        """
    )

    cleanup_raw_log = PostgresOperator(
        task_id="cleanup_raw_log",
        postgres_conn_id="data_warehouse_conn",
        sql="DELETE FROM raw_log WHERE timestamp < NOW() - INTERVAL '7 day';",
        trigger_rule="all_done"
    )

    create_dim_tables >> populate_dim_user >> populate_fact_activity >> cleanup_raw_log