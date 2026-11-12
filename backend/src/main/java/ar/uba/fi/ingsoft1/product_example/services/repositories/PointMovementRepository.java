package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
