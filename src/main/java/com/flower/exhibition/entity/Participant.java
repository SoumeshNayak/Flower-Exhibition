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

    // registration form details (name of the grower, or of the institution)
    private String name;
    private String contactPerson;
    private String mobile;
    private String telephone;
    @Column(length = 1000)
    private String address;
    private Boolean declarationAccepted;
}
