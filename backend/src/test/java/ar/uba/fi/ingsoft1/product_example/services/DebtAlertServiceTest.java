package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.events.DebtThresholdEvaluatedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.DebtAlertLevel;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

class DebtAlertServiceTest {

    private static final int DEBT_LIMIT = 50;
    private static final double WARNING_RATIO = 0.8;

    private PointBalanceService pointBalanceService;
    private ApplicationEventPublisher eventPublisher;
    private DebtAlertService service;
    private GroupMember member;

    @BeforeEach
    void setUp() {
        pointBalanceService = mock();
        eventPublisher = mock();
        service = new DebtAlertService(pointBalanceService, eventPublisher);
        ReflectionTestUtils.setField(service, "warningRatio", WARNING_RATIO);

        User user = new User("ana", "Ana", "ana@test.com", "password", UserRole.USER, null);
        Group group = new Group("Family", user);
        group.changeDebtLimit(DEBT_LIMIT);
        member = new GroupMember(group, user, GroupRole.MEMBER);
    }

    @Test
    void publishesWarningEventWithBalanceLimitAndDebt() {
        when(pointBalanceService.getBalance(member)).thenReturn(new PointBalanceDTO(-40, 0, null, 0, List.of()));

        service.evaluate(member);

        ArgumentCaptor<DebtThresholdEvaluatedEvent> captor = ArgumentCaptor.forClass(DebtThresholdEvaluatedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        DebtThresholdEvaluatedEvent event = captor.getValue();
        assertEquals(member, event.member());
        assertEquals(-40, event.balance());
        assertEquals(DEBT_LIMIT, event.debtLimit());
        assertEquals(40, event.debt());
        assertEquals(DebtAlertLevel.WARNING, event.level());
    }

    @Test
    void publishesLimitReachedEventWhenDebtEqualsTheLimit() {
        when(pointBalanceService.getBalance(member)).thenReturn(new PointBalanceDTO(-50, 0, null, 0, List.of()));

        service.evaluate(member);

        ArgumentCaptor<DebtThresholdEvaluatedEvent> captor = ArgumentCaptor.forClass(DebtThresholdEvaluatedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(DebtAlertLevel.LIMIT_REACHED, captor.getValue().level());
        assertEquals(50, captor.getValue().debt());
    }

    @Test
    void publishesNoneEventWhenBalanceIsPositive() {
        when(pointBalanceService.getBalance(member)).thenReturn(new PointBalanceDTO(20, 0, null, 0, List.of()));

        service.evaluate(member);

        ArgumentCaptor<DebtThresholdEvaluatedEvent> captor = ArgumentCaptor.forClass(DebtThresholdEvaluatedEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(DebtAlertLevel.NONE, captor.getValue().level());
        assertEquals(0, captor.getValue().debt());
    }
}
