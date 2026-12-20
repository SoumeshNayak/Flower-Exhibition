package com.flower.exhibition.server;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class TokenNotificationService {

    private final TokenPdfService pdfService;
    private final EmailService emailService;

    public boolean sendTokenEmail(String token, String contactEmail) {
        try {
            byte[] pdf = pdfService.generate(token, contactEmail);
            emailService.sendTokenEmail(contactEmail, token, pdf);
            return true;
        } catch (RuntimeException e) {
            log.error("Token email failed for token {} to {}", token, contactEmail, e);
            return false;
        }
    }
}
