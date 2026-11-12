package ar.uba.fi.ingsoft1.product_example.schemas.user;

public record GlobalStatisticsDTO(
        long totalUsers,
        long suspendedUsers,
        long activeGroups,
        double pointsInCirculation,
        double positivePointsFlow,
        double negativePointsFlow,
        double netPointsFlow) {}
