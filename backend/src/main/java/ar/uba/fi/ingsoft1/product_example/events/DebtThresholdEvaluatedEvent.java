package ar.uba.fi.ingsoft1.product_example.events;

import ar.uba.fi.ingsoft1.product_example.model.group.DebtAlertLevel;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;

public record DebtThresholdEvaluatedEvent(
        GroupMember member, double balance, int debtLimit, double debt, DebtAlertLevel level) {}
