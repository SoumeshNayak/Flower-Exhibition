package com.flower.exhibition.controller;

import com.flower.exhibition.server.AdminTokenService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/tokens")
@RequiredArgsConstructor
public class AdminTokenController {

    private final AdminTokenService tokenService;

    public record TokenCategoriesRequest(@NotEmpty List<Long> categoryIds) {}

    @DeleteMapping("/{token}")
    public Map<String, String> delete(@PathVariable String token) {
        tokenService.deleteToken(token);
        return Map.of("message", "Token " + token + " deleted");
    }

    @PutMapping("/{token}/categories")
    public AdminTokenService.TokenView setCategories(@PathVariable String token,
                                                     @Valid @RequestBody TokenCategoriesRequest req) {
        return tokenService.setCategories(token, req.categoryIds());
    }
}
