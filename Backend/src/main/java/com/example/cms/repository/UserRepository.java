package com.example.cms.repository;

import com.example.cms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Locale;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhoneNumber(String phoneNumber);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);

    default Optional<User> findByIdentifier(String identifier) {
        String id = identifier.trim();
        return id.contains("@")
                ? findByEmail(id.toLowerCase(Locale.ROOT))
                : findByPhoneNumber(id);
    }
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.phoneNumber = :phone")
    Optional<User> findByPhoneNumberForUpdate(@Param("phone") String phone);

    default Optional<User> findByIdentifierForUpdate(String identifier) {
        String id = identifier.trim();
        return id.contains("@")
                ? findByEmailForUpdate(id.toLowerCase(Locale.ROOT))
                : findByPhoneNumberForUpdate(id);
    }
}