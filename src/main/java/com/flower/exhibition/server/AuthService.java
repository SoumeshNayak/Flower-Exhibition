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



    private static final String PHONE_DOMAIN = "@phone.local";

    // The key for the OTP, the limits and the user: the email, or for a phone login the user's
    // email (a placeholder like 9876543210@phone.local for a new phone user).
    public String loginKey(String email, String phone) {
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasPhone = phone != null && !phone.isBlank();
        if (hasEmail == hasPhone) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter either an email or a phone number");
        }
        if (hasEmail) {
            String e = normalize(email);
            if (e.endsWith(PHONE_DOMAIN)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address");
            }
            return e;
        }
        return userRepo.findByPhone(phone).map(User::getEmail).orElse(phone + PHONE_DOMAIN);
    }

    private void checkPhoneLogin(String phone, LoginAs loginAs) {
        if (phone != null && loginAs == LoginAs.JUDGE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Judge login needs an email");
        }
    }

    public void requestOtp(String key, String phone, LoginAs loginAs) {
        checkPhoneLogin(phone, loginAs);
        checkEligibility(key, loginAs);
        otpService.generateAndSend(key, phone);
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

    private User findOrCreateUser(String email, String phone, LoginAs loginAs) {
        Optional<User> existing = userRepo.findByEmail(email);
        if (existing.isPresent()) {
            return existing.get();
        }
        // first-ever login: only admins (from config) and participants can be created here.
        // Judges can never be created here, they must already exist.
        User u = new User();
        u.setEmail(email);
        u.setPhone(phone);
        u.setRole(isAdmin(email) ? Role.ADMIN : Role.PARTICIPANT);
        u.setStatus(UserStatus.ACTIVE);
        return userRepo.save(u);
    }

    public AuthResponse verifyOtp(String key, String phone, String otp, LoginAs loginAs) {
        checkPhoneLogin(phone, loginAs);
        checkEligibility(key, loginAs);

        if (!otpService.verify(key, otp)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired OTP");
        }

        User user = findOrCreateUser(key, phone, loginAs);
        String token = jwtService.generate(user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getRole(), user.getEmail());
    }
}
