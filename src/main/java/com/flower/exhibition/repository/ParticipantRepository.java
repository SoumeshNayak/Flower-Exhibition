package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    Optional<Participant> findByUserId(Long userId);
    boolean existsByContactEmail(String email);
}
