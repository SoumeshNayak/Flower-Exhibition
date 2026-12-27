package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Participant;
import com.flower.exhibition.enums.ParticipantType;
import com.flower.exhibition.repository.CategoryRepository;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ParticipantRepository;
import com.flower.exhibition.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AdminTokenService {

    private final EntryRepository entryRepo;
    private final ReviewRepository reviewRepo;
    private final CategoryRepository categoryRepo;
    private final ParticipantRepository participantRepo;
    private final RegistrationQueryService registrationQueryService;

    @Transactional
    public void deleteToken(String token) {
        Entry entry = entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));
        Participant participant = entry.getParticipant();
        boolean organization = participant.getType() == ParticipantType.ORGANIZATION;

        reviewRepo.deleteByEntryId(entry.getId());
        entryRepo.delete(entry);
        if (organization) {
            // an institution can register and pay again later, so its participant record goes too
            // (the old payment record stays)
            entryRepo.flush();                 // the entry must be gone first
            participantRepo.delete(participant);
        }
    }

    public record TokenView(String token, List<AdminService.CategoryRef> categories) {}

    @Transactional
    public TokenView setCategories(String token, List<Long> categoryIds) {
        Entry entry = entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));

        List<Category> categories = replaceCategories(entry, categoryIds);
        List<AdminService.CategoryRef> refs = categories.stream()
                .sorted(Comparator.comparing(Category::getClassCode).thenComparing(Category::getSubCode))
                .map(c -> new AdminService.CategoryRef(c.getId(), c.getClassCode(), c.getSubCode(), c.getSubName()))
                .toList();
        return new TokenView(entry.getToken(), refs);
    }

    // Replace the token's categories. Marks given for a category the token no longer has are deleted.
    private List<Category> replaceCategories(Entry entry, List<Long> categoryIds) {
        Set<Long> ids = new HashSet<>(categoryIds);
        List<Category> categories = categoryRepo.findAllById(ids);
        if (categories.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category");
        }
        ParticipantType type = entry.getParticipant().getType();
        for (Category c : categories) {
            if (!c.allows(type)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        c.getSubName() + " is not open to "
                                + (type == ParticipantType.ORGANIZATION ? "organizations" : "individuals"));
            }
        }
        entry.setCategories(new HashSet<>(categories));
        reviewRepo.deleteByEntryIdAndCategoryIdNotIn(entry.getId(), ids);
        return categories;
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }

    // Admin edits the form details and the categories of a registration. Token, email and payment stay as they are.
    @Transactional
    public RegistrationQueryService.RegistrationView updateRegistration(String token,
                                                                       RegistrationService.Profile profile,
                                                                       List<Long> categoryIds) {
        Entry entry = entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));

        Participant p = entry.getParticipant();
        p.setName(profile.name().trim());
        p.setContactPerson(nz(profile.contactPerson()));
        p.setMobile(profile.mobile());
        p.setTelephone(nz(profile.telephone()));
        p.setAddress(profile.address().trim());
        if (p.getType() == ParticipantType.ORGANIZATION) {
            p.setOrgName(p.getName());
        }

        replaceCategories(entry, categoryIds);
        return registrationQueryService.toView(entry);
    }
}
