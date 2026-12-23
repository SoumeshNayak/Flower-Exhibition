package com.flower.exhibition.repository;

import com.flower.exhibition.entity.Payment;
import com.flower.exhibition.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    Optional<Payment> findTopByUserIdOrderByIdDesc(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.razorpayOrderId = :orderId")
    Optional<Payment> findForUpdateByRazorpayOrderId(@Param("orderId") String orderId);

    Optional<Payment> findByRazorpayOrderIdAndUserEmail(String razorpayOrderId, String email);

    Optional<Payment> findTopByUserIdAndStatusOrderByIdDesc(Long userId, PaymentStatus status);

    // all payments with a status, oldest first (the admin registrations list reads the paid ones in one query)
    List<Payment> findByStatusOrderByIdAsc(PaymentStatus status);

    @Query("select c.id from Payment p join p.categories c where p.id = :paymentId")
    Set<Long> findCategoryIds(@Param("paymentId") Long paymentId);

}
