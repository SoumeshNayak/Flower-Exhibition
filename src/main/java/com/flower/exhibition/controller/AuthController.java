package com.flower.exhibition.controller;

import com.flower.exhibition.dto.AuthResponse;
import com.flower.exhibition.dto.RequestOtpRequest;
import com.flower.exhibition.dto.VerifyOtpRequest;
import com.flower.exhibition.server.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.*;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/request-otp")
    public ResponseEntity<Map<String, String>> requestOtp(@Validated @RequestBody RequestOtpRequest req) {
        authService.requestOtp(req.email(), req.loginAs());
        return ResponseEntity.ok(Map.of("message", "OTP sent"));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<AuthResponse> verifyOtp(@Valid @RequestBody VerifyOtpRequest req) {
        return ResponseEntity.ok(authService.verifyOtp(req.email(), req.otp(), req.loginAs()));
    }
}