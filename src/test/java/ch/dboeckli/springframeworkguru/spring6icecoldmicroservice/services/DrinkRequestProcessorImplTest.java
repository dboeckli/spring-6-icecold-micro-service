package ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.services;

import ch.guru.springframework.spring6restmvcapi.events.DrinkRequestEvent;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class DrinkRequestProcessorImplTest {

    private final DrinkRequestProcessorImpl processor = new DrinkRequestProcessorImpl();

    @Test
    void processesDrinkRequest() {
        assertThatCode(() -> processor.processDrinkRequest(event())).doesNotThrowAnyException();
    }

    @Test
    void reinterruptsThreadWhenProcessingIsInterrupted() throws Exception {
        AtomicBoolean threadStayedInterrupted = new AtomicBoolean();

        Thread worker = new Thread(() -> {
            Thread.currentThread().interrupt();
            processor.processDrinkRequest(event());
            threadStayedInterrupted.set(Thread.currentThread().isInterrupted());
        });
        worker.start();
        worker.join(5000);

        assertThat(worker.isAlive()).isFalse();
        assertThat(threadStayedInterrupted.get()).isTrue();
    }

    private static DrinkRequestEvent event() {
        return DrinkRequestEvent.builder().build();
    }

}
