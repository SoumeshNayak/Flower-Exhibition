package com.flower.exhibition.server;

import com.flower.exhibition.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminResultsService {

    private final ReviewRepository reviewRepo;

    public record RankedToken(int rank, String token, double averageScore, long reviewCount) {}
    public record Results(List<RankedToken> winners, List<RankedToken> ranking) {}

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
}
