package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PointMovementRepository extends JpaRepository<PointMovement, Long> {

    @Query(
            """
            SELECT m
            FROM PointMovement m
            WHERE m.member.group.id = :groupId
              AND m.member.user.username = :username
            ORDER BY m.createdAt DESC
            """)
    List<PointMovement> findByMember_Group_IdAndMember_User_UsernameOrderByCreatedAtDesc(
            @Param("groupId") Long groupId, @Param("username") String username);

    @Query(
            """
            SELECT coalesce(sum(m.amount), 0)
            FROM PointMovement m
            WHERE m.member.group.id = :groupId
              AND m.member.user.id = :userId
            """)
    double sumAmountByGroupIdAndMemberUserId(@Param("groupId") Long groupId, @Param("userId") Long userId);

    @Query(
            """
            SELECT coalesce(sum(m.amount), 0)
            FROM PointMovement m
            WHERE m.member.id = :memberId
              AND m.createdAt < :before
            """)
    double sumAmountByMemberIdBefore(@Param("memberId") Long memberId, @Param("before") LocalDateTime before);

    List<PointMovement> findByMember_IdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            @Param("memberId") Long memberId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query(
            """
            SELECT m
            FROM PointMovement m
            WHERE m.member.id = :memberId
              AND m.amount > 0
              AND m.remainingAmount > 0
              AND m.expiresAt IS NOT NULL
              AND m.expiresAt <= :now
            ORDER BY m.expiresAt ASC, m.obtainedAt ASC, m.id ASC
            """)
    List<PointMovement> findExpiredLotsByMemberId(@Param("memberId") Long memberId, @Param("now") LocalDateTime now);

    @Query(
            """
            SELECT m
            FROM PointMovement m
            WHERE m.member.id = :memberId
              AND m.amount > 0
              AND m.remainingAmount > 0
              AND m.expiresAt IS NOT NULL
              AND m.expiresAt > :now
            ORDER BY m.expiresAt ASC, m.obtainedAt ASC, m.id ASC
            """)
    List<PointMovement> findAvailableLotsByMemberId(@Param("memberId") Long memberId, @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            """
            UPDATE PointMovement m
            SET m.remainingAmount = 0
            WHERE m.member.id = :memberId
              AND m.remainingAmount > 0
            """)
    int clearRemainingPointsByMemberId(@Param("memberId") Long memberId);

    @Query(
            """
            SELECT coalesce(sum(m.amount), 0)
            FROM PointMovement m
            WHERE m.amount > 0
            """)
    double sumPositiveAmount();

    @Query(
            """
            SELECT coalesce(sum(abs(m.amount)), 0)
            FROM PointMovement m
            WHERE m.amount < 0
            """)
    double sumNegativeAmount();

    @Query(
            """
            SELECT m
            FROM PointMovement m
            WHERE m.amount > 0
              AND m.remainingAmount > 0
              AND m.expiresAt IS NOT NULL
              AND m.expiresAt > :now
              AND m.expiresAt <= :soonLimit
              AND m.expirationNoticeSentAt IS NULL
            ORDER BY m.expiresAt ASC, m.obtainedAt ASC, m.id ASC
            """)
    List<PointMovement> findPendingExpirationNoticeLots(
            @Param("now") LocalDateTime now, @Param("soonLimit") LocalDateTime soonLimit);
}
