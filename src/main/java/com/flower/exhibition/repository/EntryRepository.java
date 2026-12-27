package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Entry;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EntryRepository extends JpaRepository<Entry, Long> {
    Optional<Entry> findByToken(String token);       // judge searches by token
    Optional<Entry> findByParticipantId(Long participantId);
    boolean existsByParticipantId(Long participantId);    // blocks a second upload

    // number of entries = tokens x categories
    @Query("select count(c) from Entry e join e.categories c")
    long countEntryCategories();

    @Query("""
        select count(c) from Entry e join e.categories c
        where e.id = :entryId
          and c.id in (select jc.id from User u join u.categories jc where u.id = :judgeId)
        """)
    long countSharedCategories(@Param("entryId") Long entryId, @Param("judgeId") Long judgeId);

    // all entries with their participant and categories in one query (admin results screen)
    @EntityGraph(attributePaths = {"participant", "participant.user", "categories"})
    @Query("select distinct e from Entry e")
    List<Entry> findAllWithDetails();

    @EntityGraph(attributePaths = "categories")      // load categories with the entries (avoids one query per entry)
    @Query("""
        select distinct e from Entry e join e.categories c
        where c.id in (select jc.id from User u join u.categories jc where u.id = :judgeId)
        order by e.token
        """)
    List<Entry> findEntriesSharingCategories(@Param("judgeId") Long judgeId);
}
