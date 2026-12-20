package com.flower.exhibition.dto;

import com.flower.exhibition.enums.LoginAs;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record VerifyOtpRequest(@NotBlank @Email String email,
                               @NotBlank @Pattern(regexp = "\\d{6}") String otp,
                               @NotNull LoginAs loginAs) {
}
