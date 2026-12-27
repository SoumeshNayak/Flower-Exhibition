package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Participant;
import com.flower.exhibition.entity.Review;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.ParticipantType;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.EntryRepository;
import com.flower.exhibition.repository.ReviewRepository;
import com.flower.exhibition.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Results the admin screen shows: one row per entry (a token in one category), ranked inside its category
@Service
@RequiredArgsConstructor
public class AdminEntryResultsService {

    private final EntryRepository entryRepo;
    private final ReviewRepository reviewRepo;
    private final UserRepository userRepo;

    public record ScoreView(String judgeName, double marks, String remark) {}

    public record EntryResult(String entryId, String code, String classLetter, String categoryLabel,
                              String tokenNumber, String contestantName, String participantType,
                              List<ScoreView> scores, int judgesAssigned,
                              Double average, Integer rank,
                              String contactPerson, String email, String whatsapp, String mobile,
                              String telephone, String address, String registeredOn) {}

    private record Pending(Entry entry, Category category, List<ScoreView> scores, Double rawAverage) {}

    @Transactional(readOnly = true)
    public List<EntryResult> getEntryResults() {
        // marks grouped by "entryId:categoryId"
        Map<String, List<Review>> reviews = new HashMap<>();
        for (Review r : reviewRepo.findAll()) {
            reviews.computeIfAbsent(r.getEntry().getId() + ":" + r.getCategory().getId(),
                    k -> new ArrayList<>()).add(r);
        }

        // how many approved judges cover each category
        Map<Long, Integer> judgesPerCategory = new HashMap<>();
        for (User judge : userRepo.findByRole(Role.JUDGE)) {
            if (judge.getStatus() != UserStatus.APPROVED) {
                continue;
            }
            for (Category c : judge.getCategories()) {
                judgesPerCategory.merge(c.getId(), 1, Integer::sum);
            }
        }

        // one pending row per entry and category
        List<Pending> pending = new ArrayList<>();
        for (Entry e : entryRepo.findAllWithDetails()) {
            for (Category c : e.getCategories()) {
                List<Review> list = reviews.getOrDefault(e.getId() + ":" + c.getId(), List.of());
                List<ScoreView> scores = list.stream()
                        .map(r -> new ScoreView(judgeName(r.getJudge()), r.getScore(), nullToEmpty(r.getComment())))
                        .sorted(Comparator.comparing(ScoreView::judgeName))
                        .toList();
                Double raw = list.isEmpty() ? null
                        : list.stream().mapToDouble(Review::getScore).average().orElse(0);
                pending.add(new Pending(e, c, scores, raw));
            }
        }

        // averages grouped by category and participant type, so individuals and organizations
        // are ranked separately inside each category
        Map<String, List<Double>> averagesByGroup = new HashMap<>();
        for (Pending p : pending) {
            if (p.rawAverage() != null) {
                averagesByGroup.computeIfAbsent(groupKey(p), k -> new ArrayList<>())
                        .add(p.rawAverage());
            }
        }

        List<EntryResult> results = new ArrayList<>();
        for (Pending p : pending) {
            Integer rank = null;
            if (p.rawAverage() != null) {
                rank = rankOf(averagesByGroup.get(groupKey(p)), p.rawAverage());
            }
            Participant who = p.entry().getParticipant();
            results.add(new EntryResult(
                    p.entry().getToken() + "-" + p.category().getId(),
                    p.category().getClassCode() + "/" + p.category().getSubCode(),
                    p.category().getClassCode(),
                    p.category().getSubName(),
                    p.entry().getToken(),
                    contestantName(who),
                    who.getType() == ParticipantType.ORGANIZATION ? "INSTITUTION" : "INDIVIDUAL",
                    p.scores(),
                    judgesPerCategory.getOrDefault(p.category().getId(), 0),
                    p.rawAverage() == null ? null : Math.round(p.rawAverage() * 100.0) / 100.0,
                    rank,
                    nullToEmpty(who.getContactPerson()),
                    realEmail(who.getContactEmail()),
                    nullToEmpty(who.getUser().getPhone()),
                    nullToEmpty(who.getMobile()),
                    nullToEmpty(who.getTelephone()),
                    nullToEmpty(who.getAddress()),
                    p.entry().getCreatedAt() == null ? "" : p.entry().getCreatedAt().toString()));
        }

        results.sort(Comparator
                .comparing(EntryResult::code)
                .thenComparing(EntryResult::rank, Comparator.nullsLast(Comparator.<Integer>naturalOrder()))
                .thenComparing(EntryResult::contestantName));
        return results;
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v;
    }

    // a phone-login user has the placeholder "<phone>@phone.local" as email: never show it
    private static String realEmail(String email) {
        return (email == null || email.endsWith("@phone.local")) ? "" : email;
    }

    private static String groupKey(Pending p) {
        return p.category().getId() + ":" + p.entry().getParticipant().getType();
    }

    // equal averages share a rank and the next rank follows directly (1, 2, 2, 3)
    static int rankOf(List<Double> groupAverages, double mine) {
        return (int) groupAverages.stream().distinct().filter(avg -> avg > mine).count() + 1;
    }

    private static String judgeName(User judge) {
        return (judge.getName() == null || judge.getName().isBlank()) ? judge.getEmail() : judge.getName();
    }

    private static String contestantName(Participant p) {
        if (p.getName() != null && !p.getName().isBlank()) {
            return p.getName();
        }
        if (p.getOrgName() != null && !p.getOrgName().isBlank()) {
            return p.getOrgName();
        }
        return p.getContactEmail();
    }
}
