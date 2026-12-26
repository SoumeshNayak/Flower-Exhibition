package com.flower.exhibition.dto;

import com.flower.exhibition.enums.LoginAs;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VerifyOtpRequest(@Email String email,
                               @Pattern(regexp = "\\d{10}", message = "Phone number must be 10 digits") String phone,
                               @NotBlank @Pattern(regexp = "\\d{6}") String otp,
                               @NotNull LoginAs loginAs) {
}
