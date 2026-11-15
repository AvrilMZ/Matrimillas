package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberSettlement;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupMemberSettlementRepository extends JpaRepository<GroupMemberSettlement, Long> {

    @Query(
            """
            SELECT coalesce(sum(s.pointsDeducted), 0)
            FROM GroupMemberSettlement s
            WHERE s.member.id = :memberId
            """)
    double sumPointsDeductedByMemberId(@Param("memberId") Long memberId);

    @Query(
            """
            SELECT coalesce(sum(s.pointsDeducted), 0)
            FROM GroupMemberSettlement s
            WHERE s.member.id = :memberId
              AND s.createdAt < :before
            """)
    double sumPointsDeductedByMemberIdBefore(@Param("memberId") Long memberId, @Param("before") LocalDateTime before);
}
