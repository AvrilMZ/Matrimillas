package ar.uba.fi.ingsoft1.product_example.config;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

public enum ProblemType {
    VALIDATION_ERROR("/problems/validation-error"),
    MALFORMED_REQUEST("/problems/malformed-request"),
    DUPLICATE_ENTITY("/problems/duplicate-entity"),
    ITEM_NOT_FOUND("/problems/item-not-found");

    private final String path;

    ProblemType(String path) {
        this.path = path;
    }

    public URI getUri() {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(path)
                .build()
                .toUri();
    }
}
