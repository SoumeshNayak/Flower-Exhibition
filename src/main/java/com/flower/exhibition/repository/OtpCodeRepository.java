package com.flower.exhibition.repository;

import com.flower.exhibition.entity.OtpCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {
    Optional<OtpCode> findTopByEmailOrderByIdDesc(String email);
    void deleteByEmail(String email);
}