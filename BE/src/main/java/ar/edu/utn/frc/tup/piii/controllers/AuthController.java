package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.auth.AuthResponse;
import ar.edu.utn.frc.tup.piii.dtos.auth.CheckEmailRequest;
import ar.edu.utn.frc.tup.piii.dtos.auth.OtpRequestDto;
import ar.edu.utn.frc.tup.piii.dtos.auth.OtpVerifyDto;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.services.OtpService;
import ar.edu.utn.frc.tup.piii.services.SessionStore;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    static final String SESSION_COOKIE = "pokemon_session";
    private static final int COOKIE_MAX_AGE = 60 * 60 * 24 * 7; // 7 days

    private final OtpService otpService;
    private final SessionStore sessionStore;
    private final PlayerRepository playerRepository;

    public AuthController(OtpService otpService, SessionStore sessionStore, PlayerRepository playerRepository) {
        this.otpService = otpService;
        this.sessionStore = sessionStore;
        this.playerRepository = playerRepository;
    }

    @Operation(summary = "Check email", description = "Returns whether a player account exists for the given email")
    @PostMapping("/check-email")
    public ResponseEntity<Map<String, Boolean>> checkEmail(@RequestBody @Valid CheckEmailRequest request) {
        boolean exists = playerRepository.existsByEmail(request.email());
        return ResponseEntity.ok(Map.of("exists", exists));
    }

    @Operation(summary = "Request OTP", description = "Generates a one-time code and sends it via the configured email provider")
    @PostMapping("/otp/request")
    public ResponseEntity<Void> requestOtp(@RequestBody @Valid OtpRequestDto request) {
        otpService.generate(request.email());
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Verify OTP", description = "Validates the one-time code, opens a session via httpOnly cookie, and returns the player")
    @PostMapping("/otp/verify")
    public ResponseEntity<AuthResponse> verifyOtp(
            @RequestBody @Valid OtpVerifyDto request,
            HttpServletResponse response) {
        Player player = otpService.verify(request.email(), request.code());
        String sessionId = sessionStore.create(player.getId());

        Cookie cookie = new Cookie(SESSION_COOKIE, sessionId);
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(COOKIE_MAX_AGE);
        response.addCookie(cookie);

        return ResponseEntity.ok(new AuthResponse(player));
    }

    @Operation(summary = "Logout", description = "Clears the session cookie and invalidates the server-side session")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (SESSION_COOKIE.equals(c.getName())) {
                    sessionStore.remove(c.getValue());
                    break;
                }
            }
        }

        Cookie clear = new Cookie(SESSION_COOKIE, "");
        clear.setHttpOnly(true);
        clear.setPath("/");
        clear.setMaxAge(0);
        response.addCookie(clear);

        return ResponseEntity.ok().build();
    }
}
