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
    private final WhatsAppService whatsAppService;

    // phone != null (phone login): the token goes on WhatsApp. The email is sent too, unless it is only a placeholder.
    public boolean sendToken(String token, String contactEmail, String phone) {
        boolean ok = true;
        if (phone != null) {
            try {
                byte[] pdf = pdfService.generateWithContact(token, "Registered WhatsApp: +91 " + phone);
                whatsAppService.sendToken(phone, token, pdf);
            } catch (RuntimeException e) {
                log.error("Token WhatsApp failed for token {} to {}", token, phone, e);
                ok = false;
            }
        }
        if (!contactEmail.endsWith("@phone.local")) {
            ok = sendTokenEmail(token, contactEmail) && ok;
        }
        return ok;
    }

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
