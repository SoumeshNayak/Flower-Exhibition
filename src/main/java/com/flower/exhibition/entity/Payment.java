package com.flower.exhibition.entity;

import com.flower.exhibition.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.*;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "payments")
@Getter
@Setter @NoArgsConstructor
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;                       // who started the payment

    @Column(nullable = false)
    private String orgName;

    @Column(nullable = false)
    private String orgEmail;

    // form details kept here until the payment succeeds, then copied to the participant
    private String contactPerson;
    private String mobile;
    private String telephone;
    @Column(length = 1000)
    private String address;

    @Column(nullable = false)
    private int plantCount;

    @Column(nullable = false)
    private long amountPaise;                // 10 plants = 20000

    @Column(nullable = false, unique = true)
    private String razorpayOrderId;          // "order_Abc123..."

    private String razorpayPaymentId;        // empty until paid

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;            // CREATED / PAID / FAILED

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime paidAt;

    @ManyToMany
    @JoinTable(name = "payment_categories",
            joinColumns = @JoinColumn(name = "payment_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    private Set<Category> categories = new HashSet<>();
}
