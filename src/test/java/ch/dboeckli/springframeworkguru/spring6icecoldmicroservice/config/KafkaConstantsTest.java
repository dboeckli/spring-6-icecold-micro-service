package ch.dboeckli.springframeworkguru.spring6icecoldmicroservice.config;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaConstantsTest {

    @Test
    void exposesTopicNames() {
        assertThat(KafkaConstants.DRINK_REQUEST_ICE_COLD_TOPIC).isEqualTo("drink.request.icecold");
        assertThat(KafkaConstants.DRINK_PREPARED_TOPIC).isEqualTo("drink.prepared");
    }

    @Test
    void cannotBeInstantiated() throws Exception {
        Constructor<KafkaConstants> constructor = KafkaConstants.class.getDeclaredConstructor();

        assertThat(Modifier.isPrivate(constructor.getModifiers())).isTrue();

        constructor.setAccessible(true);
        assertThat(constructor.newInstance()).isNotNull();
    }

}
