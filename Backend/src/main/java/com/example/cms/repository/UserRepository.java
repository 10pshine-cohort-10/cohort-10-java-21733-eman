package com.example.cms.repository;

import com.example.cms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Locale;
import java.util.Optional;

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
}