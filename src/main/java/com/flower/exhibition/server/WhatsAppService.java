package com.flower.exhibition.server;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Sends the login OTP and the token PDF on WhatsApp.
// When app.whatsapp.enabled is false it only writes to the log (for local tests and load tests).
@Service
@Slf4j
public class WhatsAppService {

    @Value("${app.whatsapp.enabled}")
    private boolean enabled;

    public void sendOtp(String phone, String otp) {
        if (!enabled) {
            log.info("WhatsApp is OFF (log only). OTP for {} is {}", phone, otp);
            return;
        }
        throw new IllegalStateException("WhatsApp sending is not built yet");   // Step 2b
    }

    public void sendToken(String phone, String token, byte[] pdf) {
        if (!enabled) {
            log.info("WhatsApp is OFF (log only). Token {} for {} (PDF {} bytes)", token, phone, pdf.length);
            return;
        }
        throw new IllegalStateException("WhatsApp sending is not built yet");   // Step 2b
    }
}
