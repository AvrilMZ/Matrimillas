package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.events.DebtThresholdEvaluatedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.DebtAlertLevel;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DebtAlertService {

    private final PointBalanceService pointBalanceService;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.debt.alert-threshold:0.8}")
    private double warningRatio;

    public void evaluate(GroupMember member) {
        double balance = pointBalanceService.getBalance(member).groupBalance();
        int debtLimit = member.getGroup().getDebtLimit();
        double debt = Math.max(0, -balance);
        DebtAlertLevel level = DebtAlertLevel.from(balance, debtLimit, warningRatio);

        eventPublisher.publishEvent(new DebtThresholdEvaluatedEvent(member, balance, debtLimit, debt, level));
    }
}
