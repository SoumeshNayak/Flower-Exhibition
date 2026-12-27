package com.flower.exhibition.server;


import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Review;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JudgeService {
    private final UserRepository userRepo;
    private final EntryRepository entryRepo;
    private final ReviewRepository reviewRepo;
    private final TransactionTemplate tx;     // runs each save attempt in its own transaction

    @Value("${app.max-score}")
    private int maxScore;

    private static final int MAX_REMARK_LENGTH = 60;

    // An "entry" is one token in one category. entryId looks like "0004-2" (token, category id).
    public record EntryView(String entryId, String token, Long categoryId, String code,
                            String classLetter, String categoryLabel, Double marks,
                            String remark) {}   // marks is null if not scored yet; remark is "" when there is none
    public record TokenLookup(String token, List<EntryView> entries) {}
    public record ReviewResult(String entryId, String token, String code, double score, String remark) {}
    public record JudgeProfile(String name, String email, List<String> categoryCodes) {}

    private static final Comparator<EntryView> ENTRY_ORDER =
            Comparator.comparing(EntryView::code).thenComparing(EntryView::token);

    private static String entryId(String token, Long categoryId) {
        return token + "-" + categoryId;
    }

    private static String codeOf(Category c) {
        return c.getClassCode() + "/" + c.getSubCode();
    }

    private static EntryView toView(Entry e, Category c, Review mine) {
        return new EntryView(entryId(e.getToken(), c.getId()), e.getToken(), c.getId(), codeOf(c),
                c.getClassCode(), c.getSubName(),
                mine == null ? null : mine.getScore(),
                mine == null || mine.getComment() == null ? "" : mine.getComment());
    }

    // check if the judge is approved
    private User loadApprovedJudge(String email) {
        return userRepo.findByEmail(email)
                .filter(u -> u.getRole() == Role.JUDGE && u.getStatus() == UserStatus.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Judge access revoked"));
    }
    // token = letter (I individual, A organization) + 1 to 4 digits; "i31" becomes "I0031"
    private String normalizeToken(String raw) {
        String t = raw.trim().toUpperCase();
        if (!t.matches("[IA]\\d{1,4}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter the token with its letter, e.g. I0031 or A0032");
        }
        return t.charAt(0) + String.format("%04d", Integer.parseInt(t.substring(1)));
    }
    // the judge must share at least one category with the token
    private void requireSharedCategory(Entry entry, User judge) {
        if (entryRepo.countSharedCategories(entry.getId(), judge.getId()) == 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This token is not in your categories");
        }
    }
    // Check if the entry is present?
    private Entry findEntry(String rawToken) {
        String token = normalizeToken(rawToken);
        return entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));
    }
    // this judge's reviews (mark and remark), keyed by "entryId:categoryId"
    private Map<String, Review> myReviews(Long judgeId) {
        Map<String, Review> reviews = new HashMap<>();
        for (Review r : reviewRepo.findByJudgeId(judgeId)) {
            reviews.put(r.getEntry().getId() + ":" + r.getCategory().getId(), r);
        }
        return reviews;
    }

    //Types token 7 and presses Search
    //Which of this token's categories can I score, and have I already scored them?
    @Transactional(readOnly = true)
    public TokenLookup lookupToken(String judgeEmail, String rawToken) {
        User judge = loadApprovedJudge(judgeEmail);
        Entry entry = findEntry(rawToken);
        requireSharedCategory(entry, judge);

        Set<Long> myCategoryIds = judge.getCategories().stream()
                .map(Category::getId).collect(Collectors.toSet());
        Map<String, Review> mine = myReviews(judge.getId());

        List<EntryView> entries = new ArrayList<>();
        for (Category c : entry.getCategories()) {
            if (myCategoryIds.contains(c.getId())) {
                entries.add(toView(entry, c, mine.get(entry.getId() + ":" + c.getId())));
            }
        }
        entries.sort(ENTRY_ORDER);
        return new TokenLookup(entry.getToken(), entries);
    }

//    Picks 8 and presses Submit
//    Save the marks for this token in this category, or change them if the judge already gave some
    public ReviewResult submitReview(String judgeEmail, String rawToken, Long categoryId, double score,
                                     String remark) {
        if (score < 0 || score > maxScore || (score * 2) % 1 != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Score must be between 0 and " + maxScore + ", in steps of 0.5");
        }
        String cleanRemark = remark == null ? null : remark.trim();
        if (cleanRemark != null && cleanRemark.isEmpty()) {
            cleanRemark = null;
        }
        if (cleanRemark != null && cleanRemark.length() > MAX_REMARK_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Remark can be at most " + MAX_REMARK_LENGTH + " characters");
        }
        final String savedRemark = cleanRemark;
        try {
            return tx.execute(status -> saveReview(judgeEmail, rawToken, categoryId, score, savedRemark));
        } catch (DataIntegrityViolationException e) {
            // Another request created this same mark in the same moment.
            // The row exists now, so trying again finds it and updates it.
            return tx.execute(status -> saveReview(judgeEmail, rawToken, categoryId, score, savedRemark));
        }
    }

    private ReviewResult saveReview(String judgeEmail, String rawToken, Long categoryId, double score,
                                    String remark) {
        User judge = loadApprovedJudge(judgeEmail);
        Entry entry = findEntry(rawToken);

        Category category = entry.getCategories().stream()
                .filter(c -> c.getId().equals(categoryId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "This token is not in that category"));
        boolean assigned = judge.getCategories().stream().anyMatch(c -> c.getId().equals(categoryId));
        if (!assigned) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "That category is not assigned to you");
        }

        Review review = reviewRepo.findByEntryIdAndJudgeIdAndCategoryId(entry.getId(), judge.getId(), categoryId)
                .orElseGet(() -> {
                    Review r = new Review();
                    r.setEntry(entry);
                    r.setJudge(judge);
                    r.setCategory(category);
                    return r;
                });

        review.setScore(score);
        review.setComment(remark);
        reviewRepo.save(review);
        return new ReviewResult(entryId(entry.getToken(), categoryId), entry.getToken(), codeOf(category), score,
                remark == null ? "" : remark);
    }
    // All entries (token + category) that this judge is allowed to score
    @Transactional(readOnly = true)
    public List<EntryView> listMyEntries(String judgeEmail) {
        User judge = loadApprovedJudge(judgeEmail);
        Set<Long> myCategoryIds = judge.getCategories().stream()
                .map(Category::getId).collect(Collectors.toSet());
        Map<String, Review> mine = myReviews(judge.getId());

        List<EntryView> entries = new ArrayList<>();
        for (Entry e : entryRepo.findEntriesSharingCategories(judge.getId())) {
            for (Category c : e.getCategories()) {
                if (myCategoryIds.contains(c.getId())) {
                    entries.add(toView(e, c, mine.get(e.getId() + ":" + c.getId())));
                }
            }
        }
        entries.sort(ENTRY_ORDER);
        return entries;
    }

    // The judge's own profile: name and the categories assigned to them
    @Transactional(readOnly = true)
    public JudgeProfile myProfile(String judgeEmail) {
        User judge = loadApprovedJudge(judgeEmail);
        List<String> codes = judge.getCategories().stream()
                .sorted(Comparator.comparing(Category::getClassCode).thenComparing(Category::getSubCode))
                .map(JudgeService::codeOf)
                .toList();
        String name = (judge.getName() == null || judge.getName().isBlank()) ? judge.getEmail() : judge.getName();
        return new JudgeProfile(name, judge.getEmail(), codes);
    }

    // Get all the marks given by a perticular judge
    @Transactional(readOnly = true)
    public List<ReviewResult> listMyReviews(String judgeEmail) {
        User judge = loadApprovedJudge(judgeEmail);
        return reviewRepo.findWithEntryAndCategoryByJudgeId(judge.getId()).stream()
                .map(r -> new ReviewResult(
                        entryId(r.getEntry().getToken(), r.getCategory().getId()),
                        r.getEntry().getToken(),
                        codeOf(r.getCategory()),
                        r.getScore(),
                        r.getComment() == null ? "" : r.getComment()))
                .toList();
    }

}
