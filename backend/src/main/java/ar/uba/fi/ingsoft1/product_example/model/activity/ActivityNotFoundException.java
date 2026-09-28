package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class ActivityNotFoundException extends NoSuchEntityException {
    public ActivityNotFoundException(Long activityId) {
        super(activityId, "Activity not found with id: " + activityId);
    }

    @Override
    public Long getKey() {
        return (Long) super.getKey();
    }
}
