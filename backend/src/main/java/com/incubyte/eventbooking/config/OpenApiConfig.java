package com.incubyte.eventbooking.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI bookingApi() {
        var bearer = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")
                .bearerFormat("JWT").description("Paste the token returned by POST /api/auth/login.");
        var problem = new ObjectSchema()
                .addProperty("type", new StringSchema())
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema())
                .addProperty("errors", new MapSchema().additionalProperties(new StringSchema()));
        return new OpenAPI().info(new Info().title("Event Ticket Booking API").version("1.0")
                .description("Register and log in, then use Authorize with your JWT. Event times are UTC."))
                .components(new Components().addSecuritySchemes("bearerAuth", bearer)
                        .addSchemas("ApiProblem", problem));
    }

    @Bean
    OperationCustomizer problemResponses() {
        return (operation, handler) -> {
            var responses = operation.getResponses();
            var errors = handler.getMethodAnnotation(ApiErrors.class);
            if (errors != null) {
                for (HttpStatus status : errors.value()) {
                    responses.addApiResponse(String.valueOf(status.value()), problem(status));
                }
            }
            responses.addApiResponse("500", problem(HttpStatus.INTERNAL_SERVER_ERROR));
            return operation;
        };
    }

    private ApiResponse problem(HttpStatus status) {
        return new ApiResponse().description(status.getReasonPhrase())
                .content(new Content().addMediaType("application/problem+json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiProblem"))));
    }
}
