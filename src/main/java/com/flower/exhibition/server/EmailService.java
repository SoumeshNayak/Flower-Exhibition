package com.flower.exhibition.server;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.mail.javamail.MimeMessageHelper;
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    public void sendTokenEmail(String to, String token, byte[] pdf) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject("Your Flower Exhibition token: " + token);
            helper.setText("Thank you for registering for the Flower Exhibition.\n\n"
                    + "Your token number is " + token + ".\n"
                    + "Your token is also attached as a PDF. Please keep it and show it at the exhibition.");

            helper.addAttachment("token-" + token + ".pdf", new ByteArrayResource(pdf));

            mailSender.send(message);
        } catch (MailException | MessagingException e) {
            throw new IllegalStateException("Could not send token email to " + to, e);
        }
    }
}
