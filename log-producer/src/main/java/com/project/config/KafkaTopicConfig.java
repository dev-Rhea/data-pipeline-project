package com.project.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * raw 로그 토픽을 명시적으로 생성한다.
 *
 * <p>브로커 자동 생성에 맡기면 파티션이 1개로 만들어져, 컨슈머의 concurrency 를 늘려도
 * 실제로 데이터를 받는 스레드는 하나뿐이다. 파티션 수를 컨슈머 concurrency 와 맞춰 둔다.
 * 토픽이 이미 더 적은 파티션으로 존재하면 KafkaAdmin 이 파티션을 늘린다.
 */
@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic rawLogTopic(
        @Value("${kafka.topic.raw-log:raw-user-log}") String topicName,
        @Value("${kafka.topic.raw-log.partitions:3}") int partitions,
        @Value("${kafka.topic.raw-log.replicas:1}") int replicas) {
        return TopicBuilder.name(topicName)
            .partitions(partitions)
            .replicas(replicas)
            .build();
    }
}
