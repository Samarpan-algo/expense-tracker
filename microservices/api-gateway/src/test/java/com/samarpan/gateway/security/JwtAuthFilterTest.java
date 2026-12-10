package com.samarpan.gateway.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain unit test: fake request/response objects from spring-test, no server started.
 * MockFilterChain remembers the request that was passed on, so we can see what the
 * services behind the gateway would receive.
 */
class JwtAuthFilterTest {

    private static final String SECRET = JwtServiceTest.SECRET;

    private final JwtAuthFilter filter = new JwtAuthFilter(
            new JwtService(SECRET), new ObjectMapper().findAndRegisterModules());

    @Test
    void validTokenIsForwardedWithUserIdFromToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/expenses");
        request.addHeader("Authorization", "Bearer " + TestTokens.create(SECRET, 7L, 15));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        HttpServletRequest forwarded = (HttpServletRequest) chain.getRequest();
        assertThat(forwarded).isNotNull();
        assertThat(forwarded.getHeader("X-User-Id")).isEqualTo("7");
    }

    @Test
    void invalidTokenGets401JsonAndIsNotForwarded() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/expenses");
        request.addHeader("Authorization", "Bearer not-a-real-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNull(); // never reached a service
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString())
                .contains("\"status\":401")
                .contains("\"message\":\"Invalid access token\"");
    }

    @Test
    void spoofedUserIdHeaderIsReplacedByTheOneFromTheToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/expenses");
        request.addHeader("Authorization", "Bearer " + TestTokens.create(SECRET, 7L, 15));
        request.addHeader("x-user-id", "999"); // attacker tries to read user 999's data
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        HttpServletRequest forwarded = (HttpServletRequest) chain.getRequest();
        assertThat(Collections.list(forwarded.getHeaders("X-User-Id"))).containsExactly("7");
        assertThat(Collections.list(forwarded.getHeaderNames()))
                .filteredOn(name -> name.equalsIgnoreCase("X-User-Id"))
                .hasSize(1);
    }

    @Test
    void spoofedUserIdHeaderIsRemovedOnPublicRoutesToo() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.addHeader("X-User-Id", "999");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        HttpServletRequest forwarded = (HttpServletRequest) chain.getRequest();
        assertThat(forwarded.getHeader("X-User-Id")).isNull();
        assertThat(Collections.list(forwarded.getHeaderNames())).doesNotContain("X-User-Id");
    }
}
