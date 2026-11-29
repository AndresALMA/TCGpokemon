package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.exceptions.BadRequestException;
import ar.edu.utn.frc.tup.piii.models.Player;
import ar.edu.utn.frc.tup.piii.repositories.PlayerRepository;
import ar.edu.utn.frc.tup.piii.security.SessionAuthFilter;
import ar.edu.utn.frc.tup.piii.services.OtpService;
import ar.edu.utn.frc.tup.piii.services.SessionStore;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class AuthControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private OtpService otpService;

    @MockitoBean
    private SessionStore sessionStore;

    @MockitoBean
    private PlayerRepository playerRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Nested
    @DisplayName("POST /auth/check-email")
    class CheckEmailTests {

        @Test
        @DisplayName("returns exists:true when player account exists")
        void checkEmail_existingEmail_returnsTrue() throws Exception {
            when(playerRepository.existsByEmail("ash@pallet.com")).thenReturn(true);

            mockMvc.perform(post("/auth/check-email")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ash@pallet.com\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.exists").value(true));

            verify(playerRepository).existsByEmail("ash@pallet.com");
        }

        @Test
        @DisplayName("returns exists:false when player account does not exist")
        void checkEmail_unknownEmail_returnsFalse() throws Exception {
            when(playerRepository.existsByEmail("unknown@pallet.com")).thenReturn(false);

            mockMvc.perform(post("/auth/check-email")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"unknown@pallet.com\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.exists").value(false));
        }

        @Test
        @DisplayName("returns 400 when email is blank")
        void checkEmail_blankEmail_returnsBadRequest() throws Exception {
            mockMvc.perform(post("/auth/check-email")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /auth/otp/request")
    class RequestOtpTests {

        @Test
        @DisplayName("calls otpService.generate and returns 200")
        void requestOtp_validEmail_returns200() throws Exception {
            doNothing().when(otpService).generate("ash@pallet.com");

            mockMvc.perform(post("/auth/otp/request")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ash@pallet.com\"}"))
                    .andExpect(status().isOk());

            verify(otpService).generate("ash@pallet.com");
        }

        @Test
        @DisplayName("returns 400 when email is invalid")
        void requestOtp_invalidEmail_returnsBadRequest() throws Exception {
            mockMvc.perform(post("/auth/otp/request")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"not-an-email\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /auth/otp/verify")
    class VerifyOtpTests {

        @Test
        @DisplayName("returns 200 with auth response when code is valid")
        void verifyOtp_validCode_returnsAuthResponse() throws Exception {
            Player player = new Player(1L, "Ash", "ash@pallet.com", LocalDateTime.now());
            when(otpService.verify("ash@pallet.com", "123456")).thenReturn(player);
            when(sessionStore.create(1L)).thenReturn("session-token-abc");

            mockMvc.perform(post("/auth/otp/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ash@pallet.com\",\"code\":\"123456\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.player.id").value(1))
                    .andExpect(jsonPath("$.player.username").value("Ash"))
                    .andExpect(cookie().exists(SessionAuthFilter.SESSION_COOKIE))
                    .andExpect(cookie().value(SessionAuthFilter.SESSION_COOKIE, "session-token-abc"))
                    .andExpect(cookie().httpOnly(SessionAuthFilter.SESSION_COOKIE, true))
                    .andExpect(cookie().maxAge(SessionAuthFilter.SESSION_COOKIE, 60 * 60 * 24 * 7));

            verify(otpService).verify("ash@pallet.com", "123456");
            verify(sessionStore).create(1L);
        }

        @Test
        @DisplayName("returns 400 when OTP code format is wrong")
        void verifyOtp_wrongCodeFormat_returnsBadRequest() throws Exception {
            mockMvc.perform(post("/auth/otp/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ash@pallet.com\",\"code\":\"abc\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("returns 400 when code is invalid (service throws)")
        void verifyOtp_invalidCode_returnsBadRequest() throws Exception {
            when(otpService.verify(anyString(), anyString()))
                    .thenThrow(new BadRequestException("Invalid or expired OTP"));

            mockMvc.perform(post("/auth/otp/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"ash@pallet.com\",\"code\":\"999999\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /auth/logout")
    class LogoutTests {

        @Test
        @DisplayName("returns 200 on logout without session cookie")
        void logout_noCookie_returns200() throws Exception {
            mockMvc.perform(post("/auth/logout"))
                    .andExpect(status().isOk())
                    .andExpect(cookie().maxAge(SessionAuthFilter.SESSION_COOKIE, 0));

            verify(sessionStore, never()).remove(anyString());
        }

        @Test
        @DisplayName("removes session from store when cookie present and returns 200")
        void logout_withValidCookie_removesSessionAndReturns200() throws Exception {
            mockMvc.perform(post("/auth/logout")
                            .cookie(new Cookie(SessionAuthFilter.SESSION_COOKIE, "my-session-id")))
                    .andExpect(status().isOk())
                    .andExpect(cookie().value(SessionAuthFilter.SESSION_COOKIE, ""))
                    .andExpect(cookie().maxAge(SessionAuthFilter.SESSION_COOKIE, 0));

            verify(sessionStore).remove("my-session-id");
        }

        @Test
        @DisplayName("clears cookie without removing session when unrelated cookie present")
        void logout_unrelatedCookie_clearsCookieWithoutRemoving() throws Exception {
            mockMvc.perform(post("/auth/logout")
                            .cookie(new Cookie("other", "x")))
                    .andExpect(status().isOk())
                    .andExpect(cookie().maxAge(SessionAuthFilter.SESSION_COOKIE, 0));

            verify(sessionStore, never()).remove(anyString());
        }
    }
}
