package com.incubyte.eventbooking.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OpenApiIntegrationTests {
    private MockMvc mvc;

    @BeforeEach
    void setup(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void swaggerUiAndConfigurationArePublic() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/swagger-ui/index.html")));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("/v3/api-docs"));
        mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
    }

    @Test
    void documentsPublicAndProtectedOperationsAndErrorSchemas() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Event Ticket Booking API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.schemas.LoginResponse.properties.token.type").value("string"))
                .andExpect(jsonPath("$.paths['/api/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/auth/register'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/auth/me'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/events'].get").exists())
                .andExpect(jsonPath("$.paths['/api/events/search'].get.parameters[*].name",
                        org.hamcrest.Matchers.hasItems("name", "venue", "category", "from", "to", "minPrice", "maxPrice")))
                .andExpect(jsonPath("$.paths['/api/events'].post.responses['403']").exists())
                .andExpect(jsonPath("$.paths['/api/events/{id}'].put.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/api/events/{id}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/events/{id}/add-seats'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/api/events/{id}/book'].post.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/bookings/me'].get").exists())
                .andExpect(jsonPath("$.paths['/api/bookings/{id}/cancel'].post.responses['404'].content['application/problem+json'].schema['$ref']")
                        .value("#/components/schemas/ApiProblem"));
    }
}
