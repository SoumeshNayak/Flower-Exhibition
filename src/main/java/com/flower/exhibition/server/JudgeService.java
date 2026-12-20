package com.flower.exhibition.server;


import com.flower.exhibition.entity.Entry;
import com.flower.exhibition.entity.Review;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import com.flower.exhibition.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class JudgeService {
    private final UserRepository userRepo;
    private final EntryRepository entryRepo;
    private final ReviewRepository reviewRepo;

    @Value("${app.max-score}")
    private int maxScore;

    public record TokenLookup(String token, Integer myScore) {}   // myScore is null if not scored yet
    public record ReviewResult(String token, int score) {}

    // check if the judge is approved
    private User loadApprovedJudge(String email) {
        return userRepo.findByEmail(email)
                .filter(u -> u.getRole() == Role.JUDGE && u.getStatus() == UserStatus.APPROVED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Judge access revoked"));
    }
    // check if the token is 4 digit ot not
    private String normalizeToken(String raw) {
        String t = raw.trim();
        if (!t.matches("\\d{1,4}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token must be 1 to 4 digits");
        }
        return String.format("%04d", Integer.parseInt(t));
    }
    // Check if the entry is present?
    private Entry findEntry(String rawToken) {
        String token = normalizeToken(rawToken);
        return entryRepo.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Token not found"));
    }
    //Types token 7 and presses Search
    //Does this token exist, and have I already scored it?
    @Transactional(readOnly = true)
    public TokenLookup lookupToken(String judgeEmail, String rawToken) {
        User judge = loadApprovedJudge(judgeEmail);
        Entry entry = findEntry(rawToken);

        Integer myScore = reviewRepo.findByEntryIdAndJudgeId(entry.getId(), judge.getId())
                .map(Review::getScore)
                .orElse(null);
        return new TokenLookup(entry.getToken(), myScore);
    }

//    Picks 8 and presses Submit
//    Save the score, or change it if the judge already gave one
    @Transactional
    public ReviewResult submitReview(String judgeEmail, String rawToken, int score) {
        if (score < 0 || score > maxScore) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Score must be between 0 and " + maxScore);
        }

        User judge = loadApprovedJudge(judgeEmail);
        Entry entry = findEntry(rawToken);

        Review review = reviewRepo.findByEntryIdAndJudgeId(entry.getId(), judge.getId())
                .orElseGet(() -> {
                    Review r = new Review();
                    r.setEntry(entry);
                    r.setJudge(judge);
                    return r;
                });

        review.setScore(score);
        reviewRepo.save(review);
        return new ReviewResult(entry.getToken(), score);
    }
    // Get all the review given to tokens by a perticular judge
    @Transactional(readOnly = true)
    public List<ReviewResult> listMyReviews(String judgeEmail) {
        User judge = loadApprovedJudge(judgeEmail);
        return reviewRepo.findByJudgeId(judge.getId()).stream()
                .map(r -> new ReviewResult(r.getEntry().getToken(), r.getScore()))
                .toList();
    }

}
