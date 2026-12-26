package com.flower.exhibition.repository;

import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.enums.UserStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);

    // locks this user's row until the transaction ends (used to serialize order creation)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findForUpdateByEmail(@Param("email") String email);
    List<User> findByRole(Role role);
    long countByRoleAndStatus(Role role, UserStatus status);
}
