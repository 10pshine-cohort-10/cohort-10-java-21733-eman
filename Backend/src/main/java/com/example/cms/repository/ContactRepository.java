package com.example.cms.repository;

import com.example.cms.entity.Contact;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContactRepository extends JpaRepository<Contact, Long> {

    Page<Contact> findByUserId(Long userId, Pageable pageable);

    Optional<Contact> findByIdAndUserId(Long id, Long userId);

    /**
     * Loads an owned contact with a row lock so concurrent updates/deletes are serialized.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contact c where c.id = :id and c.user.id = :userId")
    Optional<Contact> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * The pattern must already be lower-cased and escaped with '!' (see ContactService).
     */
    @Query("""
            select c from Contact c
            where c.user.id = :userId
              and (lower(c.firstName) like :pattern escape '!'
                or lower(c.lastName) like :pattern escape '!'
                or lower(concat(c.firstName, ' ', c.lastName)) like :pattern escape '!')
            """)
    Page<Contact> search(@Param("userId") Long userId, @Param("pattern") String pattern, Pageable pageable);
}
