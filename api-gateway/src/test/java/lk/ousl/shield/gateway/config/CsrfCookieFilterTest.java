package lk.ousl.shield.gateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import lk.ousl.shield.gateway.config.SecurityConfig.CsrfCookieFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;

class CsrfCookieFilterTest {

    private final CsrfCookieFilter filter = new CsrfCookieFilter();

    @Test
    void readsTheTokenSoTheCookieIsWritten() throws Exception {
        var request = new MockHttpServletRequest();
        request.setAttribute(CsrfToken.class.getName(), new DefaultCsrfToken("X-XSRF-TOKEN", "_csrf", "token-1"));
        var continued = new boolean[] {false};

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> continued[0] = true);

        assertThat(continued[0]).isTrue();
    }

    @Test
    void continuesWhenTheRequestHasNoToken() throws Exception {
        var continued = new boolean[] {false};

        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (req, res) -> continued[0] = true);

        assertThat(continued[0]).isTrue();
    }
}
