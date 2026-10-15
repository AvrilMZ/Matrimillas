package ar.uba.fi.ingsoft1.product_example.model.task;

import java.util.Date;
import java.util.Optional;

public interface CompletionVerifier {
    boolean meetsConditionsForCompletion(Task task);

    Optional<Date> completedOnDate(Task task);
}
