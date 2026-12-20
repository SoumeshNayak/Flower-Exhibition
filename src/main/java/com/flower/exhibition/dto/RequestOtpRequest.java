package com.flower.exhibition.dto;

import com.flower.exhibition.enums.LoginAs;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RequestOtpRequest(  @NotBlank @Email String email,
                                  @NotNull LoginAs loginAs) {

}
