package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByEntryIdAndJudgeId(Long entryId, Long judgeId);

    List<Review> findByJudgeId(Long judgeId);

    @Query("""
        select e.token as token,
               avg(r.score) as averageScore,
               count(r) as reviewCount
        from Review r join r.entry e
        group by e.token
        order by avg(r.score) desc, e.token asc
        """)
    List<TokenAverage> findTokenAverages();


    // NEW: a "projection", a read-only shape for the query result
    interface TokenAverage {
        String getToken();
        Double getAverageScore();
        Long getReviewCount();
    }
}
