package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.OtpVerification;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.repository.OtpVerificationRepository;
import org.junit.jupiter.api.BeforeEach;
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
public class OtpServiceTest {

    @Mock
    private OtpVerificationRepository otpVerificationRepository;

    @InjectMocks
    private OtpService otpService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(otpService, "validityMinutes", 5);
        ReflectionTestUtils.setField(otpService, "resendCooldownSeconds", 45);
        ReflectionTestUtils.setField(otpService, "maxAttempts", 5);
        ReflectionTestUtils.setField(otpService, "mockMode", true);
        ReflectionTestUtils.setField(otpService, "demoSimulatorEnabled", true);
    }

    @Test
    void testGenerateOtp_Success() {
        String mobile = "9876543210";
        when(otpVerificationRepository.countRecentOtpRequests(eq(mobile), any(LocalDateTime.class))).thenReturn(1L);
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(mobile)).thenReturn(Optional.empty());

        OtpService.OtpResult result = otpService.generateAndSendOtp(mobile);

        assertNotNull(result);
        assertEquals(mobile, result.getMobileNumber());
        assertNotNull(result.getDevOtp());
        assertTrue(result.getDevOtp().matches("\\d{6}"), "Generated OTP must be a 6-digit numeric string");
        assertTrue(result.isDemoSimulator());
        verify(otpVerificationRepository, times(1)).save(any(OtpVerification.class));
    }

    @Test
    void testGenerateOtp_RateLimitExceeded() {
        String mobile = "9876543210";
        when(otpVerificationRepository.countRecentOtpRequests(eq(mobile), any(LocalDateTime.class))).thenReturn(5L);

        assertThrows(BadRequestException.class, () -> otpService.generateAndSendOtp(mobile));
    }

    @Test
    void testVerifyOtp_Success() {
        String mobile = "9876543210";
        String otp = "123456";
        String hash = OtpService.hashOtp(otp);

        OtpVerification entity = new OtpVerification(mobile, hash, LocalDateTime.now().plusMinutes(5));
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(mobile)).thenReturn(Optional.of(entity));

        boolean verified = otpService.verifyOtp(mobile, otp);

        assertTrue(verified);
        assertTrue(entity.getIsVerified());
    }

    @Test
    void testVerifyOtp_Expired() {
        String mobile = "9876543210";
        String otp = "123456";
        String hash = OtpService.hashOtp(otp);

        OtpVerification entity = new OtpVerification(mobile, hash, LocalDateTime.now().minusMinutes(1)); // Expired
        when(otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(mobile)).thenReturn(Optional.of(entity));

        assertThrows(BadRequestException.class, () -> otpService.verifyOtp(mobile, otp));
    }
}
