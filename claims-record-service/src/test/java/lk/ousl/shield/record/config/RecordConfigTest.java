package lk.ousl.shield.record.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class RecordConfigTest {

    @Test
    void registersAsAConfiguration() {
        try (var context = new AnnotationConfigApplicationContext(RecordConfig.class)) {
            assertThat(context.getBean(RecordConfig.class)).isNotNull();
        }
    }
}
