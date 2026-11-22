package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.OtpVerification;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.repository.OtpVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DemoOtpFlowTest {

    @Mock
    private OtpVerificationRepository otpVerificationRepository;

    @InjectMocks
    private OtpService otpService;

    private final String demoMobile = "7483788227";

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(otpService, "validityMinutes", 5);
        ReflectionTestUtils.setField(otpService, "resendCooldownSeconds", 45);
        ReflectionTestUtils.setField(otpService, "maxAttempts", 5);
        ReflectionTestUtils.setField(otpService, "mockMode", true);
        ReflectionTestUtils.setField(otpService, "demoSimulatorEnabled", true);
    }

    @Test
    @DisplayName("Demo Simulator generates cryptographically random 6-digit OTP for 7483788227")
    void testDemoOtpGeneration_Random6Digit() {
        when(otpVerificationRepository.countRecentOtpRequests(eq(demoMobile), any(LocalDateTime.class))).thenReturn(0L);
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(demoMobile)).thenReturn(Optional.empty());

        OtpService.OtpResult result = otpService.generateAndSendOtp(demoMobile);

        assertNotNull(result);
        assertEquals(demoMobile, result.getMobileNumber());
        assertNotNull(result.getDevOtp(), "Demo profile must provide OTP to local UI banner");
        assertTrue(result.getDevOtp().matches("\\d{6}"), "OTP must be exactly 6 numeric digits");
        assertTrue(result.isDemoSimulator());
        assertEquals(45, result.getCooldownSeconds());
        verify(otpVerificationRepository, times(1)).save(any(OtpVerification.class));
    }

    @Test
    @DisplayName("Resend within 45 seconds is rejected by cooldown guard")
    void testResendCooldown_Rejected() {
        when(otpVerificationRepository.countRecentOtpRequests(eq(demoMobile), any(LocalDateTime.class))).thenReturn(1L);

        OtpVerification previousOtp = new OtpVerification(demoMobile, OtpService.hashOtp("111111"), LocalDateTime.now().plusMinutes(5));
        previousOtp.setLastResentAt(LocalDateTime.now().minusSeconds(20)); // Only 20s elapsed (< 45s)
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(demoMobile)).thenReturn(Optional.of(previousOtp));

        BadRequestException ex = assertThrows(BadRequestException.class, () -> otpService.generateAndSendOtp(demoMobile));
        assertTrue(ex.getMessage().contains("Please wait"));
    }

    @Test
    @DisplayName("5 consecutive invalid OTP attempts trigger lockout")
    void testLockoutAfter5FailedAttempts() {
        String correctOtp = "999888";
        String wrongOtp = "000000";
        String hash = OtpService.hashOtp(correctOtp);

        OtpVerification entity = new OtpVerification(demoMobile, hash, LocalDateTime.now().plusMinutes(5));
        entity.setAttemptCount(5); // Already reached 5 failed attempts
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(demoMobile)).thenReturn(Optional.of(entity));

        // Attempt when count is 5 triggers lockout
        BadRequestException ex = assertThrows(BadRequestException.class, () -> otpService.verifyOtp(demoMobile, wrongOtp));
        assertTrue(ex.getMessage().contains("Maximum OTP verification attempts") || ex.getMessage().contains("locked"));
    }

    @Test
    @DisplayName("Expired OTP (older than 5 minutes) is rejected")
    void testOtpExpiry_Rejected() {
        String otp = "123456";
        String hash = OtpService.hashOtp(otp);

        OtpVerification expired = new OtpVerification(demoMobile, hash, LocalDateTime.now().minusSeconds(10));
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(demoMobile)).thenReturn(Optional.of(expired));

        BadRequestException ex = assertThrows(BadRequestException.class, () -> otpService.verifyOtp(demoMobile, otp));
        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    @DisplayName("Successful verification marks OTP as verified to prevent replay")
    void testSuccessfulVerification_PreventsReplay() {
        String otp = "654321";
        String hash = OtpService.hashOtp(otp);

        OtpVerification active = new OtpVerification(demoMobile, hash, LocalDateTime.now().plusMinutes(5));
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(demoMobile)).thenReturn(Optional.of(active));

        boolean verified = otpService.verifyOtp(demoMobile, otp);
        assertTrue(verified);
        assertTrue(active.getIsVerified());
    }
}
