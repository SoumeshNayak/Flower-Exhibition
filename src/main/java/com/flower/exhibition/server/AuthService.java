package com.flower.exhibition.server;

import com.flower.exhibition.dto.AuthResponse;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.LoginAs;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final OtpService otpService;
    private final JwtService jwtService;

    @Value("${app.admin-emails}")
    private List<String> adminEmails;



    public void requestOtp(String rawEmail, LoginAs loginAs) {
        String email = rawEmail.trim().toLowerCase();
        checkEligibility(email, loginAs);
        otpService.generateAndSend(email);
    }

    private boolean isAdmin(String email) {
        return adminEmails.stream().anyMatch(a -> a.trim().equalsIgnoreCase(email));
    }

    private void checkEligibility(String email, LoginAs loginAs) {
        boolean admin = isAdmin(email);

        if (loginAs == LoginAs.JUDGE) {
            boolean approvedJudge = userRepo.findByEmail(email)
                    .map(u -> u.getRole() == Role.JUDGE && u.getStatus() == UserStatus.APPROVED)
                    .orElse(false);
            if (!admin && !approvedJudge) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not authorised as judge");
            }
        } else {
            boolean staff = !admin && userRepo.findByEmail(email)
                    .map(u -> u.getRole() != Role.PARTICIPANT).orElse(false);
            if (staff) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Use the judge login");
            }
        }
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private User findOrCreateUser(String email, LoginAs loginAs) {
        Optional<User> existing = userRepo.findByEmail(email);
        if (existing.isPresent()) {
            return existing.get();
        }
        // first-ever login: only admins (from config) and participants can be created here.
        // Judges can never be created here, they must already exist.
        User u = new User();
        u.setEmail(email);
        u.setRole(isAdmin(email) ? Role.ADMIN : Role.PARTICIPANT);
        u.setStatus(UserStatus.ACTIVE);
        return userRepo.save(u);
    }

    public AuthResponse verifyOtp(String rawEmail, String otp, LoginAs loginAs) {
        String email = normalize(rawEmail);
        checkEligibility(email, loginAs);

        if (!otpService.verify(email, otp)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        }

        User user = findOrCreateUser(email, loginAs);
        String token = jwtService.generate(user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getRole(), user.getEmail());
    }
}
