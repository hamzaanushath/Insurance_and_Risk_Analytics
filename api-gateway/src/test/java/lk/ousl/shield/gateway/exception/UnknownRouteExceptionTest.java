package lk.ousl.shield.gateway.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UnknownRouteExceptionTest {

    @Test
    void namesTheMissingPath() {
        var exception = new UnknownRouteException("/api/unknown");

        assertThat(exception).isInstanceOf(RuntimeException.class);
        assertThat(exception.getMessage()).isEqualTo("No route for /api/unknown");
    }
}
