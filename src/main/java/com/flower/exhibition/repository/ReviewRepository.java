package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Review;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    Optional<Review> findByEntryIdAndJudgeIdAndCategoryId(Long entryId, Long judgeId, Long categoryId);

    List<Review> findByJudgeId(Long judgeId);

    // a judge's marks with entry and category loaded in one query
    @EntityGraph(attributePaths = {"entry", "category"})
    List<Review> findWithEntryAndCategoryByJudgeId(Long judgeId);

    @Query("""
        select e.token as token,
               avg(r.score) as averageScore,
               count(r) as reviewCount
        from Review r join r.entry e
        group by e.token
        order by avg(r.score) desc, e.token asc
        """)
    List<TokenAverage> findTokenAverages();

    @Query("""
        select c.id as categoryId, c.classCode as classCode, c.className as className,
               c.subCode as subCode, c.subName as subName,
               e.token as token, avg(r.score) as averageScore, count(r) as reviewCount
        from Review r join r.entry e join e.categories c
        where r.category.id = c.id
        group by c.id, c.classCode, c.className, c.subCode, c.subName, e.token
        order by c.classCode, c.subCode, avg(r.score) desc, e.token
        """)
    List<TokenCategoryAverage> findTokenAveragesByCategory();

    @Modifying
    @Query("delete from Review r where r.entry.id = :entryId")
    void deleteByEntryId(@Param("entryId") Long entryId);

    // marks for categories the token no longer belongs to
    @Modifying
    @Query("delete from Review r where r.entry.id = :entryId and r.category.id not in :categoryIds")
    void deleteByEntryIdAndCategoryIdNotIn(@Param("entryId") Long entryId,
                                            @Param("categoryIds") java.util.Collection<Long> categoryIds);

    @Modifying
    @Query("delete from Review r where r.judge.id = :judgeId")
    void deleteByJudgeId(@Param("judgeId") Long judgeId);

    // every (token, category) that has at least one mark
    @Query("select distinct r.entry.id as entryId, r.category.id as categoryId from Review r")
    List<EntryCategoryPair> findScoredPairs();

    interface EntryCategoryPair {
        Long getEntryId();
        Long getCategoryId();
    }


    // NEW: a "projection", a read-only shape for the query result
    interface TokenAverage {
        String getToken();
        Double getAverageScore();
        Long getReviewCount();
    }

    interface TokenCategoryAverage {
        Long getCategoryId();
        String getClassCode();
        String getClassName();
        String getSubCode();
        String getSubName();
        String getToken();
        Double getAverageScore();
        Long getReviewCount();
    }
}
