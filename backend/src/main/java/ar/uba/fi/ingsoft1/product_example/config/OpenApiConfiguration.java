package ar.uba.fi.ingsoft1.product_example.config;

import static ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig.PUBLIC_ENDPOINTS;

import ar.uba.fi.ingsoft1.product_example.schemas.problems.InvalidCredentialsProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.problems.MissingPermissionsProblemDetail;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.Arrays;
import java.util.HashSet;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@OpenAPIDefinition(info = @Info(title = "Simple Product App Backend"))
@SecurityScheme(
        name = OpenApiConfiguration.BEARER_AUTH_SCHEME_KEY,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
@Component
public class OpenApiConfiguration {

    public static final String BEARER_AUTH_SCHEME_KEY = "BearerAuthentication";
    private static final String GROUP_INVITATION_DETAILS_PATH = "/groups/invitations/{token}";

    @Bean
    public OpenApiCustomizer customerGlobalHeaderOpenApiCustomizer() {
        return openApi -> {
            var tags = new HashSet<String>();

            // Iterate over what spring calls controllers (OpenAPI paths) and paths (OpenAPI operations)
            for (var entry : openApi.getPaths().entrySet()) {
                for (var operation : entry.getValue().readOperations()) {
                    tags.addAll(operation.getTags());
                    if (isPublicEndpoint(entry.getKey())) {
                        operation.getResponses().remove("403");
                        continue;
                    }

                    operation.addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH_SCHEME_KEY));
                    operation.getResponses().addApiResponse("401", authenticationRequiredResponse());
                    operation.getResponses().addApiResponse("403", missingPermissionsResponse());
                }
            }

            openApi.setTags(
                    tags.stream().sorted().map(name -> new Tag().name(name)).toList());
        };
    }

    private boolean isPublicEndpoint(String path) {
        return Arrays.asList(PUBLIC_ENDPOINTS).contains(path) || GROUP_INVITATION_DETAILS_PATH.equals(path);
    }

    private ApiResponse authenticationRequiredResponse() {
        return new ApiResponse()
                .description("Authentication is required")
                .content(problemContent(InvalidCredentialsProblemDetail.class));
    }

    private ApiResponse missingPermissionsResponse() {
        return new ApiResponse()
                .description("The authenticated user does not have permission")
                .content(problemContent(MissingPermissionsProblemDetail.class));
    }

    private Content problemContent(Class<?> problemType) {
        return new Content()
                .addMediaType(
                        "application/problem+json",
                        new MediaType()
                                .schema(new Schema<>().$ref("#/components/schemas/" + problemType.getSimpleName())));
    }
}
