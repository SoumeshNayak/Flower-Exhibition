package com.flower.exhibition.server;

import com.flower.exhibition.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminResultsService {

    private final ReviewRepository reviewRepo;

    public record RankedToken(int rank, String token, double averageScore, long reviewCount) {}
    public record Results(List<RankedToken> winners, List<RankedToken> ranking) {}
    public record CategoryResult(Long categoryId, String classCode, String className,
                                 String subCode, String subName,
                                 List<RankedToken> winners, List<RankedToken> ranking) {}

    @Transactional(readOnly = true)
    public Results getResults() {
        List<ReviewRepository.TokenAverage> rows = reviewRepo.findTokenAverages();

        List<RankedToken> ranking = new ArrayList<>();
        int rank = 0;
        Double previousAverage = null;

        for (int i = 0; i < rows.size(); i++) {
            ReviewRepository.TokenAverage row = rows.get(i);
            double average = row.getAverageScore();

            if (previousAverage == null || Double.compare(average, previousAverage) != 0) {
                rank = i + 1;                 // new rank only when the average changes
            }
            previousAverage = average;

            ranking.add(new RankedToken(
                    rank,
                    row.getToken(),
                    Math.round(average * 100.0) / 100.0,
                    row.getReviewCount()));
        }

        List<RankedToken> winners = ranking.stream()
                .filter(t -> t.rank() == 1)
                .toList();

        return new Results(winners, ranking);
    }

    // Winners per category: same ranking rule, applied inside each category
    @Transactional(readOnly = true)
    public List<CategoryResult> getResultsByCategory() {
        Map<Long, List<ReviewRepository.TokenCategoryAverage>> byCategory = new LinkedHashMap<>();
        for (ReviewRepository.TokenCategoryAverage row : reviewRepo.findTokenAveragesByCategory()) {
            byCategory.computeIfAbsent(row.getCategoryId(), k -> new ArrayList<>()).add(row);
        }

        List<CategoryResult> results = new ArrayList<>();
        for (List<ReviewRepository.TokenCategoryAverage> rows : byCategory.values()) {
            List<RankedToken> ranking = new ArrayList<>();
            int rank = 0;
            Double previousAverage = null;

            for (int i = 0; i < rows.size(); i++) {
                ReviewRepository.TokenCategoryAverage row = rows.get(i);
                double average = row.getAverageScore();
                if (previousAverage == null || Double.compare(average, previousAverage) != 0) {
                    rank = i + 1;
                }
                previousAverage = average;
                ranking.add(new RankedToken(rank, row.getToken(),
                        Math.round(average * 100.0) / 100.0, row.getReviewCount()));
            }

            ReviewRepository.TokenCategoryAverage first = rows.get(0);
            results.add(new CategoryResult(first.getCategoryId(), first.getClassCode(), first.getClassName(),
                    first.getSubCode(), first.getSubName(),
                    ranking.stream().filter(t -> t.rank() == 1).toList(), ranking));
        }
        return results;
    }
}
