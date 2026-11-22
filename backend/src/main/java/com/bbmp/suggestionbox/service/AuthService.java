package com.bbmp.suggestionbox.service;

import com.bbmp.suggestionbox.dto.AuthDtos;
import com.bbmp.suggestionbox.entity.AdminUser;
import com.bbmp.suggestionbox.entity.User;
import com.bbmp.suggestionbox.exception.BadRequestException;
import com.bbmp.suggestionbox.exception.UnauthorizedException;
import com.bbmp.suggestionbox.repository.AdminUserRepository;
import com.bbmp.suggestionbox.repository.UserRepository;
import com.bbmp.suggestionbox.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private OtpService otpService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthDtos.AuthResponse loginOrRegisterCitizenWithOtp(AuthDtos.VerifyOtpRequest request) {
        // 1. Verify OTP
        otpService.verifyOtp(request.getMobileNumber(), request.getOtp());

        // 2. Lookup or create Citizen User
        User user = userRepository.findByMobileNumber(request.getMobileNumber())
                .orElseGet(() -> {
                    User newUser = new User(request.getMobileNumber(), User.Role.CITIZEN);
                    newUser.setIsMobileVerified(true);
                    newUser.setFullName(request.getFullName() != null && !request.getFullName().isBlank() ? request.getFullName() : "Citizen (" + request.getMobileNumber().substring(6) + ")");
                    return newUser;
                });

        user.setIsMobileVerified(true);
        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName());
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            user.setEmail(request.getEmail());
        }
        if (request.getLocality() != null && !request.getLocality().isBlank()) {
            user.setLocality(request.getLocality());
        }
        if (request.getWardNumber() != null) {
            user.setWardNumber(request.getWardNumber());
        }
        if (request.getPreferredLanguage() != null && !request.getPreferredLanguage().isBlank()) {
            user.setPreferredLanguage(request.getPreferredLanguage());
        }

        user = userRepository.save(user);

        // 3. Generate JWT Token
        String token = jwtTokenProvider.generateTokenFromUserId(user.getId(), user.getMobileNumber(), user.getRole().name());

        AuthDtos.AuthResponse response = new AuthResponseBuilder()
                .withUser(user)
                .withToken(token)
                .build();

        return response;
    }

    public AuthDtos.AuthResponse loginOfficial(AuthDtos.OfficialLoginRequest request) {
        User user = userRepository.findByEmail(request.getIdentifier())
                .or(() -> userRepository.findByMobileNumber(request.getIdentifier()))
                .orElseThrow(() -> new UnauthorizedException("Invalid official credentials"));

        if (user.getRole() == User.Role.CITIZEN) {
            throw new UnauthorizedException("Citizen accounts cannot log in to the Official portal.");
        }

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid password. Please check your credentials.");
        }

        if (!user.getIsActive()) {
            throw new UnauthorizedException("Account is inactive. Please contact the BBMP Administrator.");
        }

        String token = jwtTokenProvider.generateTokenFromUserId(user.getId(), user.getEmail() != null ? user.getEmail() : user.getMobileNumber(), user.getRole().name());

        AuthResponseBuilder builder = new AuthResponseBuilder().withUser(user).withToken(token);

        Optional<AdminUser> adminUser = adminUserRepository.findByUserId(user.getId());
        adminUser.ifPresent(au -> {
            if (au.getDepartment() != null) {
                builder.withDepartmentName(au.getDepartment().getName());
            }
        });

        return builder.build();
    }

    public AuthDtos.UserProfileDto getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found"));

        AuthDtos.UserProfileDto dto = new AuthDtos.UserProfileDto();
        dto.setId(user.getId());
        dto.setMobileNumber(user.getMobileNumber());
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        dto.setLocality(user.getLocality());
        dto.setWardNumber(user.getWardNumber());
        dto.setPreferredLanguage(user.getPreferredLanguage());
        dto.setRole(user.getRole().name());
        return dto;
    }

    @Transactional
    public AuthDtos.UserProfileDto updateUserProfile(Long userId, AuthDtos.UserProfileDto updateDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found"));

        if (updateDto.getFullName() != null) user.setFullName(updateDto.getFullName());
        if (updateDto.getEmail() != null) user.setEmail(updateDto.getEmail());
        if (updateDto.getLocality() != null) user.setLocality(updateDto.getLocality());
        if (updateDto.getWardNumber() != null) user.setWardNumber(updateDto.getWardNumber());
        if (updateDto.getPreferredLanguage() != null) user.setPreferredLanguage(updateDto.getPreferredLanguage());

        user = userRepository.save(user);
        return getUserProfile(user.getId());
    }

    private static class AuthResponseBuilder {
        private final AuthDtos.AuthResponse response = new AuthDtos.AuthResponse();

        public AuthResponseBuilder withUser(User user) {
            response.setUserId(user.getId());
            response.setMobileNumber(user.getMobileNumber());
            response.setFullName(user.getFullName());
            response.setEmail(user.getEmail());
            response.setRole(user.getRole().name());
            response.setWardNumber(user.getWardNumber());
            return this;
        }

        public AuthResponseBuilder withToken(String token) {
            response.setToken(token);
            return this;
        }

        public AuthResponseBuilder withDepartmentName(String deptName) {
            response.setDepartmentName(deptName);
            return this;
        }

        public AuthDtos.AuthResponse build() {
            return response;
        }
    }
}
