package com.flower.exhibition.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categories",
       uniqueConstraints = @UniqueConstraint(columnNames = {"class_code", "sub_code"}))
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
}
