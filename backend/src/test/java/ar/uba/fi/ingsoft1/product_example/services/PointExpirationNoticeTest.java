package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PointExpirationNoticeTest {

    private static final Long GROUP_ID = 1L;
    private static final Long MEMBER_ID = 100L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 10, 0);

    private PointMovementRepository pointMovementRepository;
    private PointExpirationNoticeMailService mailService;
    private PointMovementServiceImpl service;

    private GroupMember member;
    private PointMovement lot;

    @BeforeEach
    void setup() {
        pointMovementRepository = mock(PointMovementRepository.class);
        mailService = mock(PointExpirationNoticeMailService.class);
        service = new PointMovementServiceImpl(
                pointMovementRepository,
                mock(ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository.class));
        ReflectionTestUtils.setField(service, "pointExpirationNoticeMailService", mailService);

        User user = new User("pepe", "Pepe", "pepe@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", 10L);
        Group group = new Group("Family", user);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = new GroupMember(group, user, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);

        lot = new PointMovement(member, PointMovementType.TASK, "r", "d", 10.0);
        lot.setId(1L);
        ReflectionTestUtils.setField(lot, "expiresAt", NOW.plusDays(3));
        ReflectionTestUtils.setField(lot, "remainingAmount", 10.0);
    }

    @Test
    void sendsNoticeForExpiringPoints() {
        when(pointMovementRepository.findPendingExpirationNoticeLots(any(), any()))
                .thenReturn(List.of(lot));

        service.notifyExpiringPoints();

        verify(mailService).sendNotice(eq("pepe@test.com"), eq("Family"), eq(10.0), eq(NOW.plusDays(3)));
        assertNotNull(lot.getExpirationNoticeSentAt());
    }

    @Test
    void doesNotSendWhenNoPendingLots() {
        when(pointMovementRepository.findPendingExpirationNoticeLots(any(), any()))
                .thenReturn(List.of());

        service.notifyExpiringPoints();

        verify(mailService, never()).sendNotice(any(), any(), any(double.class), any());
    }
}
