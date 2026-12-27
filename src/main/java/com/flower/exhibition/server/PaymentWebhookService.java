package com.flower.exhibition.server;

import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Participant;
import com.flower.exhibition.entity.Payment;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.ParticipantType;
import com.flower.exhibition.enums.PaymentStatus;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ParticipantRepository;
import com.flower.exhibition.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookService {
    private final PaymentRepository paymentRepo;
    private final ParticipantRepository participantRepo;
    private final EntryRepository entryRepo;

    public record Completed(String token, String orgEmail, String phone) {
    }

    @Transactional
    public Optional<Completed> markPaid(String orderId, String razorpayPaymentId) {

        Optional<Payment> opt = paymentRepo.findForUpdateByRazorpayOrderId(orderId);
        if (opt.isEmpty()) {
            log.warn("Webhook for unknown order {}", orderId);
            return Optional.empty();
        }
        Payment payment = opt.get();
        if (payment.getStatus() == PaymentStatus.PAID) {
            log.info("Duplicate webhook for order {}, ignored", orderId);
            return Optional.empty();                       // duplicate webhook, already done
        }
        payment.setStatus(PaymentStatus.PAID);
        payment.setRazorpayPaymentId(razorpayPaymentId);
        payment.setPaidAt(LocalDateTime.now());

        User user = payment.getUser();
        if (participantRepo.findByUserId(user.getId()).isPresent()
                || participantRepo.existsByContactEmail(payment.getOrgEmail())) {
            log.error("Order {} is PAID but registration conflicts, needs manual review", orderId);
            return Optional.empty();
        }
        Participant participant = new Participant();
        participant.setUser(user);
        participant.setType(ParticipantType.ORGANIZATION);
        participant.setOrgName(payment.getOrgName());
        participant.setContactEmail(payment.getOrgEmail());
        participant.setName(payment.getOrgName());
        participant.setContactPerson(payment.getContactPerson());
        participant.setMobile(payment.getMobile());
        participant.setTelephone(payment.getTelephone());
        participant.setAddress(payment.getAddress());
        participant.setDeclarationAccepted(true);
        participantRepo.save(participant);

        Entry entry = new Entry();
        entry.setParticipant(participant);
        entry.setCategories(new HashSet<>(payment.getCategories()));
        entry = entryRepo.save(entry);
        entry.setToken("A" + String.format("%04d", entry.getId())); // A = organization

        return Optional.of(new Completed(entry.getToken(), payment.getOrgEmail(), user.getPhone()));
    }

    @Transactional
    public void markFailed(String orderId) {
        paymentRepo.findForUpdateByRazorpayOrderId(orderId).ifPresent(p -> {
            if (p.getStatus() == PaymentStatus.CREATED) {
                p.setStatus(PaymentStatus.FAILED);
            }
        });
    }
}
