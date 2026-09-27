package ar.uba.fi.ingsoft1.product_example.config;

import java.net.URI;

public enum ProblemType {
    VALIDATION_ERROR("urn:product-example:problem:validation-error"),
    MALFORMED_REQUEST("urn:product-example:problem:malformed-request"),
    DUPLICATE_ENTITY("urn:product-example:problem:duplicate-entity"),
    ITEM_NOT_FOUND("urn:product-example:problem:item-not-found");

    private final URI uri;

    ProblemType(String value) {
        this.uri = URI.create(value);
    }

    public URI getUri() {
        return uri;
    }
}
