package ar.uba.fi.ingsoft1.product_example.model.activity.strategy;

import ar.uba.fi.ingsoft1.product_example.model.activity.ApprovalMode;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ApprovalStrategyFactory {

    private final Map<ApprovalMode, ApprovalStrategy> strategies;

    public ApprovalStrategyFactory(List<ApprovalStrategy> strategyList) {
        this.strategies =
                strategyList.stream().collect(Collectors.toMap(ApprovalStrategy::getApprovalMode, Function.identity()));
    }

    public ApprovalStrategy getStrategy(ApprovalMode mode) {
        ApprovalStrategy strategy = strategies.get(mode);
        if (strategy == null) {
            throw new IllegalArgumentException("There is no strategy configured for method: " + mode);
        }
        return strategy;
    }
}
