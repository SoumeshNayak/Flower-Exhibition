package com.flower.exhibition.controller;

import com.flower.exhibition.server.AdminTokenService;
import com.flower.exhibition.server.RegistrationQueryService;
import com.flower.exhibition.server.RegistrationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/registrations")
@RequiredArgsConstructor
public class AdminRegistrationController {

    private final RegistrationQueryService queryService;
    private final AdminTokenService tokenService;

    public record UpdateRequest(
            @NotBlank String name,
            String contactPerson,
            @NotBlank @Pattern(regexp = "\\d{10}", message = "Mobile number must be 10 digits") String mobile,
            String telephone,
            @NotBlank String address,
            @NotEmpty List<Long> categoryIds) {}

    @GetMapping
    public List<RegistrationQueryService.RegistrationView> list() {
        return queryService.listAll();
    }

    // {token} is the registration id shown on the admin screen
    @PutMapping("/{token}")
    public RegistrationQueryService.RegistrationView update(@PathVariable String token,
                                                            @Valid @RequestBody UpdateRequest req) {
        return tokenService.updateRegistration(token,
                new RegistrationService.Profile(req.name(), req.contactPerson(), req.mobile(),
                        req.telephone(), req.address()),
                req.categoryIds());
    }
}
