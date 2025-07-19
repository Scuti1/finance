package com.scuti.finance.service;

import com.scuti.finance.dto.*;
import com.scuti.finance.entity.User;
import com.scuti.finance.exception.BusinessException;
import com.scuti.finance.repository.UserRepository;
import com.scuti.finance.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final EmailService emailService;

    @Value("${otp.expiration.minutes}")
    private int otpExpirationMinutes;

    @Transactional
    public void registerUser(RegisterRequest request) {
        // Check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email is already in use");
        }

        // Create new user
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        userRepository.save(user);
    }

    public JwtResponse authenticateUser(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String jwt = jwtUtils.generateToken(userDetails);

        return JwtResponse.builder()
                .token("Bearer " + jwt)
                .build();
    }

    @Transactional(readOnly = true)
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String email = authentication.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("User not found"));
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException("User not found with this email"));

        // Generate 4-digit OTP
        String otp = generateOtp();

        // Set OTP and expiry time
        user.setResetPasswordOtp(otp);
        user.setResetPasswordOtpExpiryTime(LocalDateTime.now().plusMinutes(otpExpirationMinutes));

        // Save user with OTP
        userRepository.save(user);

        // Send OTP via email
//        emailService.sendOtpEmail(user.getEmail(), otp);
    }

    @Transactional(readOnly = true)
    public boolean verifyOtp(VerifyOtpRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException("User not found with this email"));

        // Check if OTP exists and is valid
        if (user.getResetPasswordOtp() == null || user.getResetPasswordOtpExpiryTime() == null) {
            throw new BusinessException("No OTP request found");
        }

        // Check if OTP is expired
        if (LocalDateTime.now().isAfter(user.getResetPasswordOtpExpiryTime())) {
            throw new BusinessException("OTP has expired");
        }

        // Verify OTP
        if (!user.getResetPasswordOtp().equals(request.getOtp())) {
            throw new BusinessException("Invalid OTP");
        }

        return true;
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        // First verify the OTP
        VerifyOtpRequest verifyRequest = new VerifyOtpRequest(request.getEmail(), request.getOtp());
        verifyOtp(verifyRequest);

        // Get user and update password
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new BusinessException("User not found with this email"));

        // Update password
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));

        // Clear OTP data
        user.setResetPasswordOtp(null);
        user.setResetPasswordOtpExpiryTime(null);

        // Save user
        userRepository.save(user);
    }

    private String generateOtp() {
        Random random = new Random();
        int otp = 1000 + random.nextInt(9000); // 4-digit OTP
        return String.valueOf(otp);
    }
}
