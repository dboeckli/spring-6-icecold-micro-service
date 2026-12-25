package ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.config;

import ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.test.config.ComposeTestSupport;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.util.Collection;
import java.util.concurrent.TimeUnit;

import static ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.listener.DrinkRequestListener.GROUP_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Slf4j
@ActiveProfiles("it")
@Testcontainers
class KafkaConfigIT {

    @Container
    static final ComposeContainer COMPOSE_CONTAINER = ComposeTestSupport.composeContainer(KafkaConfigIT.class)
        .withExposedService(ComposeTestSupport.KAFKA_SERVICE, ComposeTestSupport.KAFKA_PORT,
                Wait.forHealthcheck().withStartupTimeout(Duration.ofMinutes(5)));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        ComposeTestSupport.registerKafkaProperties(registry, COMPOSE_CONTAINER);
    }

    @Autowired
    private KafkaAdmin kafkaAdmin;

    @Test
    void shouldHaveRequiredTopics() {
        try (AdminClient adminClient = AdminClient.create(kafkaAdmin.getConfigurationProperties())) {
            await().atMost(30, TimeUnit.SECONDS).untilAsserted(() -> {
                ListTopicsResult topicsResult = adminClient.listTopics();
                log.info("Topic list: {}", topicsResult.names().get());
                Collection<TopicListing> topics = topicsResult.listings().get(5, TimeUnit.SECONDS);

                assertThat(topics).extracting(TopicListing::name).contains(KafkaConstants.DRINK_REQUEST_ICE_COLD_TOPIC);
            });

            await().atMost(30, TimeUnit.SECONDS).untilAsserted(() -> {
                ListGroupsResult consumerGroupsResult = adminClient.listGroups();
                Collection<GroupListing> groups = consumerGroupsResult.all().get(5, TimeUnit.SECONDS);

                assertThat(groups).extracting(GroupListing::groupId).contains(GROUP_ID);
            });
        }
    }

}