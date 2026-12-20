package com.flower.exhibition.entity;

import com.flower.exhibition.enums.ParticipantType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "participants")
@Getter
@Setter @NoArgsConstructor
public class Participant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ParticipantType type;

    // only filled when type == ORGANIZATION
    private String orgName;

    @Column(nullable = false, unique = true)
    private String contactEmail;
}
