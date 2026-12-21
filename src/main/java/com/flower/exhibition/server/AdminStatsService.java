package com.flower.exhibition.server;

import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ReviewRepository;
import com.flower.exhibition.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminStatsService {

    private final EntryRepository entryRepo;
    private final UserRepository userRepo;
    private final ReviewRepository reviewRepo;

    // registrations = tokens, entries = token x category, scoredEntries = entries with at least one mark
    public record Stats(long registrations, long entries, long judges, long scoredEntries) {}

    @Transactional(readOnly = true)
    public Stats getStats() {
        return new Stats(
                entryRepo.count(),
                entryRepo.countEntryCategories(),
                userRepo.countByRoleAndStatus(Role.JUDGE, UserStatus.APPROVED),
                reviewRepo.findScoredPairs().size());
    }
}
