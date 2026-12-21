package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.CategoryRepository;
import com.flower.exhibition.repository.ReviewRepository;
import com.flower.exhibition.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepo;
    private final CategoryRepository categoryRepo;
    private final ReviewRepository reviewRepo;

    @Value("${app.admin-emails}")
    private List<String> adminEmails;

    @Transactional
    public User approveJudge(String rawEmail, String name) {
        String email = rawEmail.trim().toLowerCase();

        if (isAdminEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This is an admin email");
        }

        User user = userRepo.findByEmail(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setRole(Role.JUDGE);
            return u;
        });

        if (user.getRole() != Role.JUDGE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This email is already registered as " + user.getRole());
        }

        if (user.getStatus() == UserStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A judge with this email already exists");
        }

        user.setStatus(UserStatus.APPROVED);
        if (name != null && !name.isBlank()) {
            user.setName(name.trim());
        }
        return userRepo.save(user);
    }

    @Transactional
    public User blockJudge(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();

        User user = userRepo.findByEmail(email)
                .filter(u -> u.getRole() == Role.JUDGE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Judge not found"));

        user.setStatus(UserStatus.BLOCKED);
        return userRepo.save(user);
    }

    public List<User> listJudges() {
        return userRepo.findByRole(Role.JUDGE);
    }

    public record CategoryRef(Long id, String classCode, String subCode, String name) {}
    public record JudgeView(Long id, String name, String email, UserStatus status, List<CategoryRef> categories) {}

    @Transactional
    public JudgeView setCategories(String rawEmail, List<Long> categoryIds) {
        String email = rawEmail.trim().toLowerCase();

        User judge = userRepo.findByEmail(email)
                .filter(u -> u.getRole() == Role.JUDGE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Judge not found"));

        return applyCategories(judge, categoryIds);
    }

    @Transactional
    public JudgeView setCategoriesById(Long judgeId, List<Long> categoryIds) {
        User judge = userRepo.findById(judgeId)
                .filter(u -> u.getRole() == Role.JUDGE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Judge not found"));
        return applyCategories(judge, categoryIds);
    }

    private JudgeView applyCategories(User judge, List<Long> categoryIds) {
        Set<Long> ids = new HashSet<>(categoryIds);
        List<Category> categories = categoryRepo.findAllById(ids);
        if (categories.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category");
        }

        judge.setCategories(new HashSet<>(categories));
        return toView(judge);
    }

    // Remove a judge: their marks are deleted, the login is blocked and the categories are cleared
    @Transactional
    public void removeJudge(Long judgeId) {
        User judge = userRepo.findById(judgeId)
                .filter(u -> u.getRole() == Role.JUDGE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Judge not found"));
        reviewRepo.deleteByJudgeId(judge.getId());
        judge.setStatus(UserStatus.BLOCKED);
        judge.getCategories().clear();
    }

    @Transactional(readOnly = true)
    public List<JudgeView> listJudgeViews() {
        return userRepo.findByRole(Role.JUDGE).stream().map(this::toView).toList();
    }

    private JudgeView toView(User u) {
        List<CategoryRef> refs = u.getCategories().stream()
                .sorted(Comparator.comparing(Category::getClassCode).thenComparing(Category::getSubCode))
                .map(c -> new CategoryRef(c.getId(), c.getClassCode(), c.getSubCode(), c.getSubName()))
                .toList();
        return new JudgeView(u.getId(), u.getName(), u.getEmail(), u.getStatus(), refs);
    }

    private boolean isAdminEmail(String email) {
        return adminEmails.stream().anyMatch(a -> a.trim().equalsIgnoreCase(email));
    }
}
