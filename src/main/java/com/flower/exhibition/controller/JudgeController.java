package com.flower.exhibition.controller;

import com.flower.exhibition.server.JudgeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/judge")
@RequiredArgsConstructor
public class JudgeController {

    private final JudgeService judgeService;

    public record SubmitReviewRequest(
            @NotBlank String token,
            @NotNull Integer score) {}

    @GetMapping("/tokens")
    public List<JudgeService.TokenSummary> myTokens(Authentication auth) {
        return judgeService.listMyTokens(auth.getName());
    }

    @GetMapping("/tokens/{token}")
    public JudgeService.TokenLookup lookup(@PathVariable String token, Authentication auth) {
        return judgeService.lookupToken(auth.getName(), token);
    }

    @PostMapping("/reviews")
    public JudgeService.ReviewResult submit(@Valid @RequestBody SubmitReviewRequest req,
                                            Authentication auth) {
        return judgeService.submitReview(auth.getName(), req.token(), req.score());
    }

    @GetMapping("/reviews")
    public List<JudgeService.ReviewResult> myReviews(Authentication auth) {
        return judgeService.listMyReviews(auth.getName());
    }
}
