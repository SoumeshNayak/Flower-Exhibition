package com.flower.exhibition.server;

import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Payment;
import com.flower.exhibition.enums.PaymentStatus;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ParticipantRepository;
import com.flower.exhibition.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PaymentStatusService {

    private final PaymentRepository paymentRepo;
    private final ParticipantRepository participantRepo;
    private final EntryRepository entryRepo;

    public record StatusResponse(String status, String token) {}

    @Transactional(readOnly = true)
    public StatusResponse getStatus(String loginEmail, String orderId) {
        Payment payment = paymentRepo.findByRazorpayOrderIdAndUserEmail(orderId, loginEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        String token = null;
        if (payment.getStatus() == PaymentStatus.PAID) {
            token = participantRepo.findByUserId(payment.getUser().getId())
                    .flatMap(p -> entryRepo.findByParticipantId(p.getId()))
                    .map(Entry::getToken)
                    .orElse(null);
        }
        return new StatusResponse(payment.getStatus().name(), token);
    }
}
