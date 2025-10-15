package com.example.capsule.repository;

import com.example.capsule.entity.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvitationRepository extends JpaRepository<Invitation, Long> {
    Optional<Invitation> findByInviteToken(String inviteToken);
    List<Invitation> findByRecipientContact(String contact);

    @Query("SELECT i FROM Invitation i WHERE i.status = :status AND i.expiresAt < :currentTime")
    List<Invitation> findByStatusAndExpiresAtBefore(@Param("status") String status,
                                                    @Param("currentTime") LocalDateTime currentTime);
}