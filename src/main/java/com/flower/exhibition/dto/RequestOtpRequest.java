package com.flower.exhibition.dto;

import com.flower.exhibition.enums.LoginAs;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;

public record RequestOtpRequest(  @Email String email,
                                  @Pattern(regexp = "\\d{10}", message = "Phone number must be 10 digits") String phone,
                                  @NotNull LoginAs loginAs) {

}
