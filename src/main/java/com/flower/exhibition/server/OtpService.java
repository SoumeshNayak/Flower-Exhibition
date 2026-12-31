package com.flower.exhibition.server;

import com.flower.exhibition.entity.OtpCode;
import com.flower.exhibition.repository.OtpCodeRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OtpService {

    private final OtpCodeRepository otpRepo;
    private final PasswordEncoder encoder;
    private final WhatsAppService whatsAppService;
    private final JavaMailSender mailSender;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.otp.expiry-minutes}")
    private int expiryMinutes;
    @Value("${app.otp.max-attempts}")   private int maxAttempts;
    @Value("${spring.mail.username}")   private String fromAddress;

    @Transactional
    // key = the user's email (for a phone login: the placeholder or saved email). phone = null means send by email.
    public void generateAndSend(String key, String phone) {
        otpRepo.deleteByEmail(key);                          // only one live OTP per key

        String otp = String.format("%06d", random.nextInt(1_000_000));

        OtpCode code = new OtpCode();
        code.setEmail(key);
        code.setCodeHash(encoder.encode(otp));               // hash, never plain
        code.setExpiresAt(LocalDateTime.now().plusMinutes(expiryMinutes));
        otpRepo.save(code);

        if (phone != null) {
            whatsAppService.sendOtp(phone, otp);
            return;
        }

        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(fromAddress);
        msg.setTo(key);
        msg.setSubject("Your login OTP");
        msg.setText("Your OTP is " + otp + ". It is valid for " + expiryMinutes + " minutes.");
        mailSender.send(msg);
    }

    @Transactional
    public boolean verify(String email, String otp) {
        Optional<OtpCode> opt = otpRepo.findTopByEmailOrderByIdDesc(email);
        if (opt.isEmpty()) return false;

        OtpCode code = opt.get();
        if (code.getExpiresAt().isBefore(LocalDateTime.now()) || code.getAttempts() >= maxAttempts) {
            otpRepo.delete(code);
            return false;
        }
        if (!encoder.matches(otp, code.getCodeHash())) {
            code.setAttempts(code.getAttempts() + 1);        // saved automatically at commit
            return false;                                    // return, don't throw (see above)
        }
        otpRepo.delete(code);                                // single use
        return true;
    }
}
