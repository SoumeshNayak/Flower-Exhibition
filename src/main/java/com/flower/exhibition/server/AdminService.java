package com.flower.exhibition.server;

import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepo;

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

    private boolean isAdminEmail(String email) {
        return adminEmails.stream().anyMatch(a -> a.trim().equalsIgnoreCase(email));
    }
}
