package ar.uba.fi.ingsoft1.product_example.model.task;

public enum TaskStatus {
    DELETED,
    EXPIRED {
        @Override
        public boolean isOpen(Task task) {
            return task.hasPendingSubmission();
        }
    },
    COMPLETED,
    ACTIVE {
        @Override
        public boolean isOpen(Task task) {
            return true;
        }
    };

    public boolean isOpen(Task task) {
        return false;
    }
}
