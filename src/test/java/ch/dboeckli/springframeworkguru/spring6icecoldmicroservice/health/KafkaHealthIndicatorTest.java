package ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.health;

import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.DescribeClusterResult;
import org.apache.kafka.clients.admin.GroupListing;
import org.apache.kafka.clients.admin.ListGroupsOptions;
import org.apache.kafka.clients.admin.ListGroupsResult;
import org.apache.kafka.clients.admin.ListTopicsResult;
import org.apache.kafka.clients.admin.TopicListing;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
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

    @Test
    void createsAdminClientLazilyOnceAndClosesItOnShutdown() {
        AdminClient adminClient = mockAdminClient();
        try (MockedStatic<AdminClient> adminClientStatic = mockStatic(AdminClient.class)) {
            adminClientStatic.when(() -> AdminClient.create(ArgumentMatchers.<Map<String, Object>>any()))
                .thenReturn(adminClient);

            KafkaHealthIndicator indicator = newHealthIndicator(successfulKafkaTemplate());

            try {
                assertThat(indicator.health().getStatus()).isEqualTo(Status.UP);
                assertThat(indicator.health().getStatus()).isEqualTo(Status.UP);
                adminClientStatic.verify(() -> AdminClient.create(ArgumentMatchers.<Map<String, Object>>any()));
            }
            finally {
                indicator.shutdown();
            }

            verify(adminClient).close();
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

    private KafkaTemplate<String, Object> successfulKafkaTemplate() {
        KafkaTemplate<String, Object> kafkaTemplate = mockKafkaTemplate();
        SendResult<String, Object> sendResult = mock(SendResult.class);
        when(sendResult.getRecordMetadata())
            .thenReturn(new RecordMetadata(new TopicPartition("health-check", 0), 0L, 0, 0L, 0, 0));
        when(kafkaTemplate.send(anyString(), any())).thenReturn(CompletableFuture.completedFuture(sendResult));
        return kafkaTemplate;
    }

    private AdminClient mockAdminClient() {
        AdminClient adminClient = mock(AdminClient.class);

        ListGroupsResult groupsResult = mock(ListGroupsResult.class);
        when(groupsResult.all()).thenReturn(KafkaFuture.<Collection<GroupListing>>completedFuture(List.of()));
        when(adminClient.listGroups(any(ListGroupsOptions.class))).thenReturn(groupsResult);

        DescribeClusterResult cluster = mock(DescribeClusterResult.class);
        when(cluster.clusterId()).thenReturn(KafkaFuture.completedFuture("test-cluster"));
        when(cluster.nodes()).thenReturn(KafkaFuture.<Collection<Node>>completedFuture(List.of()));
        when(adminClient.describeCluster(any())).thenReturn(cluster);

        ListTopicsResult topicsResult = mock(ListTopicsResult.class);
        when(topicsResult.listings()).thenReturn(KafkaFuture.<Collection<TopicListing>>completedFuture(List.of()));
        when(adminClient.listTopics()).thenReturn(topicsResult);

        return adminClient;
    }

}
