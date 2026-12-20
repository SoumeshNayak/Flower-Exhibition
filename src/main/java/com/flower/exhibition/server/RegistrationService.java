package com.flower.exhibition.server;

import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Participant;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.ParticipantType;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RegistrationService {
    private final UserRepository userRepo;
    private final ParticipantRepository participantRepo;
    private final EntryRepository entryRepo;
    public record RegistrationResult(String token, String contactEmail, boolean alreadyRegistered) {}

    @Transactional
    public RegistrationResult registerIndividual(String loginEmail) {
        // If not the user then not allowed
        User user = userRepo.findByEmail(loginEmail)
                .filter(u -> u.getRole() == Role.PARTICIPANT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a participant"));
        // if user is already part then return it else create new participant
        Participant participant = participantRepo.findByUserId(user.getId())
                .orElseGet(() -> {
                    Participant p = new Participant();
                    p.setUser(user);
                    p.setType(ParticipantType.INDIVIDUAL);
                    p.setContactEmail(loginEmail);
                    return participantRepo.save(p);
                });
        // if participant is not an individual then throw error
        if (participant.getType() != ParticipantType.INDIVIDUAL) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This login is registered as an organization");
        }
        // if user is already participant then return the existing token
        Optional<Entry> existing = entryRepo.findByParticipantId(participant.getId());
        if (existing.isPresent()) {
            return new RegistrationResult(existing.get().getToken(), participant.getContactEmail(), true);
        }

        // OR else create a new entry and return it
        Entry entry = new Entry();
        entry.setParticipant(participant);
        entry = entryRepo.save(entry);                       // id is assigned here

        if (entry.getId() > 9999) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Registration is full");
        }
        entry.setToken(String.format("%04d", entry.getId())); // saved automatically at commit

        return new RegistrationResult(entry.getToken(), participant.getContactEmail(), false);

    }


}
