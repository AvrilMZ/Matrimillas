package ar.uba.fi.ingsoft1.product_example.model.task;

import java.util.Date;
import java.util.Optional;

public enum ApprovalMethod implements CompletionVerifier {
    NO_APPROVAL_NEEDED {
        @Override
        public boolean meetsConditionsForCompletion(Task task) {
            return true;
        }

        @Override
        public Optional<Date> completedOnDate(Task task) {
            // TODO fetch first submission creation date
            return Optional.empty();
        }
    },
    ONE_REVIEWER_APPROVED {
        @Override
        public boolean meetsConditionsForCompletion(Task task) {
            // TODO
            return false;
        }

        @Override
        public Optional<Date> completedOnDate(Task task) {
            // TODO fetch first approval creation date
            return Optional.empty();
        }
    },
    ALL_REVIEWERS_APPROVED {
        @Override
        public boolean meetsConditionsForCompletion(Task task) {
            // TODO
            return false;
        }

        @Override
        public Optional<Date> completedOnDate(Task task) {
            // TODO fetch last approval creation date
            return Optional.empty();
        }
    }
}
