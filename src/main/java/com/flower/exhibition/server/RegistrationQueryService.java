package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Participant;
import com.flower.exhibition.enums.ParticipantType;
import com.flower.exhibition.enums.PaymentStatus;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ParticipantRepository;
import com.flower.exhibition.repository.PaymentRepository;
import com.flower.exhibition.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// Builds the "registration" the screens show: who, which token, which categories, what was paid
@Service
@RequiredArgsConstructor
public class RegistrationQueryService {

    private final EntryRepository entryRepo;
    private final ParticipantRepository participantRepo;
    private final PaymentRepository paymentRepo;
    private final UserRepository userRepo;

    public record RegistrationView(String id, String tokenNumber, String participantType,
                                   String name, String contactPerson, String mobile, String email,
                                   String telephone, String address, List<String> entryCodes,
                                   String paymentMethod, boolean declarationAccepted,
                                   long amount, String createdAt) {}

    @Transactional(readOnly = true)
    public Optional<RegistrationView> myRegistration(String loginEmail) {
        return userRepo.findByEmail(loginEmail)
                .flatMap(u -> participantRepo.findByUserId(u.getId()))
                .flatMap(p -> entryRepo.findByParticipantId(p.getId()))
                .map(this::toView);
    }

    @Transactional(readOnly = true)
    public List<RegistrationView> listAll() {
        return entryRepo.findAll(Sort.by("id")).stream().map(this::toView).toList();
    }

    public RegistrationView toView(Entry e) {
        Participant p = e.getParticipant();
        boolean org = p.getType() == ParticipantType.ORGANIZATION;

        long amountRupees = 0;
        if (org) {
            amountRupees = paymentRepo.findTopByUserIdAndStatusOrderByIdDesc(p.getUser().getId(), PaymentStatus.PAID)
                    .map(pay -> pay.getAmountPaise() / 100)
                    .orElse(0L);
        }
        String name = p.getName() != null ? p.getName() : (org && p.getOrgName() != null ? p.getOrgName() : p.getContactEmail());

        List<String> codes = e.getCategories().stream()
                .sorted(Comparator.comparing(Category::getClassCode).thenComparing(Category::getSubCode))
                .map(c -> c.getClassCode() + "/" + c.getSubCode())
                .toList();

        return new RegistrationView(
                e.getToken(), e.getToken(),
                org ? "INSTITUTION" : "INDIVIDUAL",
                name, nz(p.getContactPerson()), nz(p.getMobile()), p.getContactEmail(),
                nz(p.getTelephone()), nz(p.getAddress()), codes,
                org ? "ONLINE" : "NONE",
                Boolean.TRUE.equals(p.getDeclarationAccepted()),
                amountRupees,
                e.getCreatedAt() == null ? "" : e.getCreatedAt().toString());
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
