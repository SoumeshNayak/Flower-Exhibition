package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.CategoryRepository;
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

    @Value("${app.admin-emails}")
    private List<String> adminEmails;

    @Transactional
    public User approveJudge(String rawEmail) {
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

        user.setStatus(UserStatus.APPROVED);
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
    public record JudgeView(String email, UserStatus status, List<CategoryRef> categories) {}

    @Transactional
    public JudgeView setCategories(String rawEmail, List<Long> categoryIds) {
        String email = rawEmail.trim().toLowerCase();

        User judge = userRepo.findByEmail(email)
                .filter(u -> u.getRole() == Role.JUDGE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Judge not found"));

        Set<Long> ids = new HashSet<>(categoryIds);
        List<Category> categories = categoryRepo.findAllById(ids);
        if (categories.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category");
        }

        judge.setCategories(new HashSet<>(categories));
        return toView(judge);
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
        return new JudgeView(u.getEmail(), u.getStatus(), refs);
    }

    private boolean isAdminEmail(String email) {
        return adminEmails.stream().anyMatch(a -> a.trim().equalsIgnoreCase(email));
    }
}
