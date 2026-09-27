package ar.uba.fi.ingsoft1.product_example.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import jakarta.validation.Constraint;
import jakarta.validation.Valid;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.aop.support.AopUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.HandlerMethod;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;

import static ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig.PUBLIC_ENDPOINTS;

@OpenAPIDefinition(
        info = @Info(title = "Simple Product App Backend")
)
@SecurityScheme(
        name = OpenApiConfiguration.BEARER_AUTH_SCHEME_KEY,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
@Component
public class OpenApiConfiguration {

    public static final String BEARER_AUTH_SCHEME_KEY = "Bearer Authentication";

    @Bean
    public OperationCustomizer validationResponseCustomizer(ApplicationContext applicationContext) {
        return (operation, handlerMethod) -> {
            if (hasValidation(handlerMethod)) {
                findAdviceResponse(applicationContext, MethodArgumentNotValidException.class)
                        .ifPresent(response -> operation.getResponses()
                                .computeIfAbsent(response.getKey(), ignored -> response.getValue()));
            }
            return operation;
        };
    }

    @Bean
    public OpenApiCustomizer customerGlobalHeaderOpenApiCustomizer() {
        return openApi -> {
            for (var endpoint : openApi.getPaths().entrySet()) {
                for (var operation : endpoint.getValue().readOperations()) {
                    if (Arrays.asList(PUBLIC_ENDPOINTS).contains(endpoint.getKey())) {
                        operation.getResponses().remove("403");
                    } else {
                        operation.addSecurityItem(
                                new SecurityRequirement()
                                        .addList(BEARER_AUTH_SCHEME_KEY)
                        );
                    }
                }
            }
        };
    }

    private boolean hasValidation(HandlerMethod handlerMethod) {
        return handlerMethod.hasMethodAnnotation(Validated.class)
                || handlerMethod.getBeanType().isAnnotationPresent(Validated.class)
                || Arrays.stream(handlerMethod.getMethodParameters())
                .anyMatch(this::parameterHasValidation);
    }

    private boolean parameterHasValidation(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(Valid.class)
                || Arrays.stream(parameter.getParameterAnnotations())
                .map(Annotation::annotationType)
                .anyMatch(annotation -> annotation.isAnnotationPresent(Constraint.class));
    }

    private Optional<Map.Entry<String, io.swagger.v3.oas.models.responses.ApiResponse>> findAdviceResponse(
            ApplicationContext applicationContext,
            Class<? extends Throwable> exceptionType
    ) {
        return applicationContext.getBeansWithAnnotation(RestControllerAdvice.class).values().stream()
                .map(AopUtils::getTargetClass)
                .flatMap(type -> Arrays.stream(ReflectionUtils.getAllDeclaredMethods(type)))
                .filter(method -> handles(method, exceptionType))
                .flatMap(method -> Arrays.stream(method.getAnnotationsByType(ApiResponse.class)))
                .map(this::toOpenApiResponse)
                .findFirst();
    }

    private boolean handles(Method method, Class<? extends Throwable> exceptionType) {
        var exceptionHandler = method.getAnnotation(ExceptionHandler.class);
        return exceptionHandler != null
                && Arrays.stream(exceptionHandler.value())
                .anyMatch(handledType -> handledType.isAssignableFrom(exceptionType)
                        || exceptionType.isAssignableFrom(handledType));
    }

    private Map.Entry<String, io.swagger.v3.oas.models.responses.ApiResponse> toOpenApiResponse(
            ApiResponse annotation
    ) {
        var response = new io.swagger.v3.oas.models.responses.ApiResponse()
                .description(annotation.description());
        var content = new io.swagger.v3.oas.models.media.Content();

        for (Content declaredContent : annotation.content()) {
            var mediaType = new io.swagger.v3.oas.models.media.MediaType();
            if (declaredContent.schema().implementation() != Void.class) {
                mediaType.setSchema(new io.swagger.v3.oas.models.media.Schema<>()
                        .$ref("#/components/schemas/" + declaredContent.schema().implementation().getSimpleName()));
            }
            for (ExampleObject example : declaredContent.examples()) {
                mediaType.example(example.value());
            }
            content.addMediaType(declaredContent.mediaType(), mediaType);
        }
        response.setContent(content);
        return Map.entry(annotation.responseCode(), response);
    }
}
