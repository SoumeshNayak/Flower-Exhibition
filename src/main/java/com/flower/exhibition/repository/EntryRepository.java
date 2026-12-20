package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Entry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EntryRepository extends JpaRepository<Entry, Long> {
    Optional<Entry> findByToken(String token);       // judge searches by token
    Optional<Entry> findByParticipantId(Long participantId);
    boolean existsByParticipantId(Long participantId);    // blocks a second upload
}
