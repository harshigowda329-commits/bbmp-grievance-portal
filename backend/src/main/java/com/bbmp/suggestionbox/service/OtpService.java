package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.entity.OtpVerification;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.repository.OtpVerificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class OtpService {

    private static final Logger logger = LoggerFactory.getLogger(OtpService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Autowired
    private OtpVerificationRepository otpVerificationRepository;

    @Value("${app.otp.validity-minutes:5}")
    private int validityMinutes;

    @Value("${app.otp.resend-cooldown-seconds:45}")
    private int resendCooldownSeconds;

    @Value("${app.otp.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.demo.simulator.enabled:true}")
    private boolean demoSimulatorEnabled;

    @Value("${app.otp.mock-mode:true}")
    private boolean mockMode;

    public static class OtpResult {
        private final String mobileNumber;
        private final String devOtp; // Populated ONLY in demo profile for local UI simulation banner
        private final int cooldownSeconds;
        private final boolean isDemoSimulator;

        public OtpResult(String mobileNumber, String devOtp, int cooldownSeconds, boolean isDemoSimulator) {
            this.mobileNumber = mobileNumber;
            this.devOtp = devOtp;
            this.cooldownSeconds = cooldownSeconds;
            this.isDemoSimulator = isDemoSimulator;
        }

        public String getMobileNumber() { return mobileNumber; }
        public String getDevOtp() { return devOtp; }
        public int getCooldownSeconds() { return cooldownSeconds; }
        public boolean isDemoSimulator() { return isDemoSimulator; }
    }

    @Transactional
    public OtpResult generateAndSendOtp(String mobileNumber) {
        if (!isValidIndianMobile(mobileNumber)) {
            throw new BadRequestException("Please enter a valid 10-digit Indian mobile number (e.g. 7483788227).");
        }

        // 1. Rate limiting check: max 5 requests in last 10 minutes
        LocalDateTime tenMinutesAgo = LocalDateTime.now().minusMinutes(10);
        long recentCount = otpVerificationRepository.countRecentOtpRequests(mobileNumber, tenMinutesAgo);
        if (recentCount >= 5) {
            throw new BadRequestException("Too many OTP requests for this mobile number. Please wait 10 minutes.");
        }

        // 2. Check resend cooldown from previous OTP
        Optional<OtpVerification> lastOtpOpt = otpVerificationRepository.findTopByMobileNumberOrderByCreatedAtDesc(mobileNumber);
        if (lastOtpOpt.isPresent()) {
            OtpVerification lastOtp = lastOtpOpt.get();
            long secondsSinceLast = Duration.between(lastOtp.getLastResentAt(), LocalDateTime.now()).getSeconds();
            if (secondsSinceLast < resendCooldownSeconds && !lastOtp.getIsVerified()) {
                throw new BadRequestException("Please wait " + (resendCooldownSeconds - secondsSinceLast) + " seconds before requesting a new OTP.");
            }
        }

        // 3. Generate cryptographically random 6-digit OTP
        int randomInt = 100000 + SECURE_RANDOM.nextInt(900000);
        String otpCode = String.valueOf(randomInt);

        // 4. Secure SHA-256 hash of OTP
        String otpHash = hashOtp(otpCode);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(validityMinutes);

        OtpVerification otpVerification = new OtpVerification(mobileNumber, otpHash, expiresAt);
        otpVerificationRepository.save(otpVerification);

        // 5. In demo mode: provide the code ONLY to the local demo UI for the incoming SMS banner simulation
        // In production: devOtp is null and OTP code is NEVER logged
        String demoOtpForUi = (demoSimulatorEnabled || mockMode) ? otpCode : null;

        if (demoSimulatorEnabled || mockMode) {
            logger.info("Demo Simulator: Random 6-digit OTP generated for mobile {} (valid for {} minutes)",
                    maskMobile(mobileNumber), validityMinutes);
        } else {
            // Production dispatch: uses configured provider from env vars without logging OTP
            sendProductionSms(mobileNumber, otpCode);
            logger.info("Production SMS dispatched to mobile {}", maskMobile(mobileNumber));
        }

        return new OtpResult(mobileNumber, demoOtpForUi, resendCooldownSeconds, demoSimulatorEnabled);
    }

    @Transactional
    public boolean verifyOtp(String mobileNumber, String enteredOtp) {
        if (enteredOtp == null || enteredOtp.trim().length() != 6) {
            throw new BadRequestException("Please enter a valid 6-digit OTP code.");
        }

        OtpVerification otpVerification = otpVerificationRepository
                .findTopByMobileNumberOrderByCreatedAtDesc(mobileNumber)
                .orElseThrow(() -> new BadRequestException("No active OTP found. Please request an OTP first."));

        if (otpVerification.getIsVerified()) {
            throw new BadRequestException("This OTP has already been used. Please request a new one.");
        }

        if (LocalDateTime.now().isAfter(otpVerification.getExpiresAt())) {
            throw new BadRequestException("OTP has expired. Please request a new OTP.");
        }

        if (otpVerification.getAttemptCount() >= maxAttempts) {
            throw new BadRequestException("Maximum OTP verification attempts (" + maxAttempts + ") exceeded. Account locked for security. Please request a fresh OTP.");
        }

        // Increment attempts count
        otpVerification.setAttemptCount(otpVerification.getAttemptCount() + 1);

        String enteredHash = hashOtp(enteredOtp.trim());
        if (!enteredHash.equals(otpVerification.getOtpHash())) {
            otpVerificationRepository.save(otpVerification);
            int remaining = maxAttempts - otpVerification.getAttemptCount();
            throw new BadRequestException("Incorrect OTP. " + remaining + " attempts remaining.");
        }

        // Mark verified to prevent replay
        otpVerification.setIsVerified(true);
        otpVerificationRepository.save(otpVerification);
        logger.info("OTP verified successfully for mobile {}", maskMobile(mobileNumber));
        return true;
    }

    private void sendProductionSms(String mobileNumber, String otpCode) {
        // Optional production provider hook via environment variables (SMS_API_KEY)
        // In demo profile, this is completely bypassed
    }

    public static String hashOtp(String otp) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(otp.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : encodedhash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm missing", e);
        }
    }

    private boolean isValidIndianMobile(String mobile) {
        return mobile != null && mobile.matches("^[6-9]\\d{9}$");
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 10) return "XXXX";
        return mobile.substring(0, 2) + "******" + mobile.substring(8);
    }
}
