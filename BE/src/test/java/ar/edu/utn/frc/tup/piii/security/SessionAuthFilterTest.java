package ar.edu.utn.frc.tup.piii.security;

import ar.edu.utn.frc.tup.piii.exceptions.ForbiddenException;
import ar.edu.utn.frc.tup.piii.exceptions.UnauthorizedException;
import ar.edu.utn.frc.tup.piii.services.SessionStore;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SessionAuthFilterTest {

    private SessionStore sessionStore;
    private SessionAuthFilter filter;

    @BeforeEach
    void setUp() {
        sessionStore = mock(SessionStore.class);
        filter = new SessionAuthFilter(sessionStore);
    }

    @Test
    void validCookie_setsAuthPlayerAttribute() throws Exception {
        when(sessionStore.getPlayerId("token-1")).thenReturn(7L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(SessionAuthFilter.SESSION_COOKIE, "token-1"));

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SessionAuthFilter.currentPlayer(request)).isEqualTo(7L);
    }

    @Test
    void unknownToken_leavesRequestAnonymous() throws Exception {
        when(sessionStore.getPlayerId("bad")).thenReturn(null);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(SessionAuthFilter.SESSION_COOKIE, "bad"));

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SessionAuthFilter.currentPlayer(request)).isNull();
    }

    @Test
    void noCookies_leavesRequestAnonymous() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();

        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SessionAuthFilter.currentPlayer(request)).isNull();
    }

    @Test
    void requirePlayer_withoutSession_throwsUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThatThrownBy(() -> SessionAuthFilter.requirePlayer(request))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void assertPlayer_mismatch_throwsForbidden() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(SessionAuthFilter.AUTH_PLAYER_ID, 7L);
        assertThatThrownBy(() -> SessionAuthFilter.assertPlayer(request, 8L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void assertPlayer_match_passes() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(SessionAuthFilter.AUTH_PLAYER_ID, 7L);
        assertThatCode(() -> SessionAuthFilter.assertPlayer(request, 7L))
                .doesNotThrowAnyException();
    }
}
