package ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.config;

import io.opentelemetry.api.OpenTelemetry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenTelemetryAppenderInitializerTest {

    @Test
    void installsAppenderWhenOpenTelemetryIsAvailable() {
        ObjectProvider<OpenTelemetry> openTelemetry = mockOpenTelemetryProvider();
        when(openTelemetry.getIfAvailable()).thenReturn(OpenTelemetry.noop());

        assertThatCode(() -> new OpenTelemetryAppenderInitializer(openTelemetry).afterPropertiesSet())
            .doesNotThrowAnyException();
    }

    @Test
    void skipsInstallWhenOpenTelemetryIsNotAvailable() {
        ObjectProvider<OpenTelemetry> openTelemetry = mockOpenTelemetryProvider();
        when(openTelemetry.getIfAvailable()).thenReturn(null);

        assertThatCode(() -> new OpenTelemetryAppenderInitializer(openTelemetry).afterPropertiesSet())
            .doesNotThrowAnyException();
    }

    @SuppressWarnings("unchecked")
    private ObjectProvider<OpenTelemetry> mockOpenTelemetryProvider() {
        return mock(ObjectProvider.class);
    }

}
