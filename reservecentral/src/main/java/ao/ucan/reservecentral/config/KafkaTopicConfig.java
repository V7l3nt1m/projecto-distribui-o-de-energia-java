package ao.ucan.reservecentral.config; // ajustar o package por módulo

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic energiaEventsTopic() {
        return TopicBuilder.name("energia.events")
                .partitions(3)
                .replicas(1)
                .build();
    }
}