package com.flower.exhibition.entity;

import jakarta.persistence.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "otp_codes", indexes = @Index(columnList = "email"))
@Getter
@Setter @NoArgsConstructor
public class OtpCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String codeHash;       // never the plain OTP

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    private int attempts = 0;
}
