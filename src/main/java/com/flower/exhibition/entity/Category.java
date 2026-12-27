package com.flower.exhibition.entity;

import com.flower.exhibition.enums.CategoryScope;
import com.flower.exhibition.enums.ParticipantType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categories",
       uniqueConstraints = @UniqueConstraint(columnNames = {"class_code", "sub_code", "applies_to"}))
@Getter @Setter @NoArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 5)
    private String classCode;      // "B"

    @Column(nullable = false)
    private String className;      // "Cut Rose - Hybrid Tea"

    @Column(nullable = false, length = 5)
    private String subCode;        // "a", or "-" when the class has no subclasses

    @Column(nullable = false)
    private String subName;        // "Red and near Red Colours"

    // BOTH for most categories; a few exist only for individuals or only for organizations
    @Enumerated(EnumType.STRING)
    @Column(name = "applies_to", nullable = false, length = 20,
            columnDefinition = "varchar(20) not null default 'BOTH'")
    private CategoryScope appliesTo = CategoryScope.BOTH;

    public boolean allows(ParticipantType type) {
        return appliesTo.allows(type);
    }
}
