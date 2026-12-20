package com.flower.exhibition.controller;

import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.server.AdminResultsService;
import com.flower.exhibition.server.AdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/judges")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    public record JudgeRequest(@NotBlank @Email String email) {}

    public record JudgeCategoriesRequest(@NotBlank @Email String email,
                                         @NotNull List<Long> categoryIds) {}

    public record JudgeResponse(String email, UserStatus status) {
        static JudgeResponse from(User u) {
            return new JudgeResponse(u.getEmail(), u.getStatus());
        }
    }

    @PostMapping("/approve")
    public JudgeResponse approve(@Valid @RequestBody JudgeRequest req) {
        return JudgeResponse.from(adminService.approveJudge(req.email()));
    }

    @PostMapping("/block")
    public JudgeResponse block(@Valid @RequestBody JudgeRequest req) {
        return JudgeResponse.from(adminService.blockJudge(req.email()));
    }

    @PutMapping("/categories")
    public AdminService.JudgeView setCategories(@Valid @RequestBody JudgeCategoriesRequest req) {
        return adminService.setCategories(req.email(), req.categoryIds());
    }

    @GetMapping
    public List<AdminService.JudgeView> list() {
        return adminService.listJudgeViews();
    }

    @RestController
    @RequestMapping("/api/admin/results")
    @RequiredArgsConstructor
    public class AdminResultsController {

        private final AdminResultsService resultsService;

        @GetMapping
        public AdminResultsService.Results results() {
            return resultsService.getResults();
        }

        @GetMapping("/by-category")
        public List<AdminResultsService.CategoryResult> byCategory() {
            return resultsService.getResultsByCategory();
        }
    }
}
