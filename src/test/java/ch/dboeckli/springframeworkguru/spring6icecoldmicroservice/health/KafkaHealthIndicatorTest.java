package ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.health;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KafkaHealthIndicatorTest {

    private static final String BOOTSTRAP_SERVERS = "localhost:9092";

    @Test
    void healthIsDownWhenKafkaSendFails() {
        KafkaTemplate<String, Object> kafkaTemplate = mockKafkaTemplate();
        CompletableFuture<SendResult<String, Object>> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new IllegalStateException("Kafka unavailable"));
        when(kafkaTemplate.send(anyString(), any())).thenReturn(failedFuture);

        Health health = newHealthIndicator(kafkaTemplate).health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("kafkaBootstrapServers", BOOTSTRAP_SERVERS);
    }

    @Test
    void healthReinterruptsWhenKafkaSendIsInterrupted() {
        KafkaTemplate<String, Object> kafkaTemplate = mockKafkaTemplate();
        CompletableFuture<SendResult<String, Object>> interruptedFuture = new CompletableFuture<>() {
            @Override
            public SendResult<String, Object> get(long timeout, TimeUnit unit) throws InterruptedException {
                throw new InterruptedException("Interrupted while waiting for Kafka");
            }
        };
        when(kafkaTemplate.send(anyString(), any())).thenReturn(interruptedFuture);

        try {
            Health health = newHealthIndicator(kafkaTemplate).health();

            assertThat(Thread.currentThread().isInterrupted()).isTrue();
            assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        }
        finally {
            Thread.interrupted();
        }
    }

    private KafkaHealthIndicator newHealthIndicator(KafkaTemplate<String, Object> kafkaTemplate) {
        KafkaAdmin kafkaAdmin = new KafkaAdmin(Map.of("bootstrap.servers", BOOTSTRAP_SERVERS));

        return new KafkaHealthIndicator(kafkaTemplate, kafkaAdmin, BOOTSTRAP_SERVERS);
    }

    @SuppressWarnings("unchecked")
    private KafkaTemplate<String, Object> mockKafkaTemplate() {
        return mock(KafkaTemplate.class);
    }

}
