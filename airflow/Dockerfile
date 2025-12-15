FROM apache/airflow:2.8.1-python3.11

RUN pip install "apache-airflow-providers-postgres>=5.0.0"

USER airflow

RUN mkdir -p /opt/airflow/dags

ENV AIRFLOW_HOME=/opt/airflow