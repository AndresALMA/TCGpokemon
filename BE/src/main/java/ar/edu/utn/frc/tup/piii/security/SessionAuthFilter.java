package ar.edu.utn.frc.tup.piii.security;

import ar.edu.utn.frc.tup.piii.services.SessionStore;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Resolves the {@code pokemon_session} cookie into the authenticated player id and exposes it as a
 * request attribute (RNF-05). The filter never rejects requests by itself; endpoints that require
 * identity call {@link #requirePlayer(HttpServletRequest)} or
 * {@link #assertPlayer(HttpServletRequest, Long)}.
 */
@Component
public class SessionAuthFilter extends OncePerRequestFilter {

    public static final String SESSION_COOKIE = "pokemon_session";
    public static final String AUTH_PLAYER_ID = "authPlayerId";

    private final SessionStore sessionStore;

    public SessionAuthFilter(SessionStore sessionStore) {
        this.sessionStore = sessionStore;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Long playerId = resolvePlayer(request);
        if (playerId != null) {
            request.setAttribute(AUTH_PLAYER_ID, playerId);
        }
        filterChain.doFilter(request, response);
    }

    private Long resolvePlayer(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (SESSION_COOKIE.equals(cookie.getName())) {
                return sessionStore.getPlayerId(cookie.getValue());
            }
        }
        return null;
    }

    /** The authenticated player id, or {@code null} when the request carries no valid session. */
    public static Long currentPlayer(HttpServletRequest request) {
        Object value = request.getAttribute(AUTH_PLAYER_ID);
        return value instanceof Long playerId ? playerId : null;
    }

    /** The authenticated player id; throws {@code UnauthorizedException} when absent. */
    public static Long requirePlayer(HttpServletRequest request) {
        Long playerId = currentPlayer(request);
        if (playerId == null) {
            throw new ar.edu.utn.frc.tup.piii.exceptions.UnauthorizedException(
                    "A valid session is required for this operation.");
        }
        return playerId;
    }

    /** Asserts the authenticated player matches the identity claimed in the request payload. */
    public static void assertPlayer(HttpServletRequest request, Long claimedPlayerId) {
        Long authenticated = requirePlayer(request);
        if (!authenticated.equals(claimedPlayerId)) {
            throw new ar.edu.utn.frc.tup.piii.exceptions.ForbiddenException(
                    "Session player " + authenticated + " cannot act as player " + claimedPlayerId + ".");
        }
    }
}
