package com.flower.exhibition;

import com.flower.exhibition.server.EmailService;
import com.flower.exhibition.server.TokenPdfService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class EmailServiceTest {

    @Autowired
    EmailService emailService;
    @Autowired
    TokenPdfService pdfService;

    @Test
    void sendSampleEmail() {
        byte[] pdf = pdfService.generate("0099", "you@example.com");
        emailService.sendTokenEmail("soumeshnayak2210@gmail.com", "0099", pdf);
    }
}
