package com.example.backendLearning.config;

import com.example.backendLearning.modules.product.controller.ProductController;
import com.example.backendLearning.modules.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProductController.class, properties = {
        "OIDC_ISSUER_URI=https://issuer.example.test",
        "OIDC_AUDIENCE=backend-learning"
})
@Import(ApiSecurityConfig.class)
@ActiveProfiles("prod")
class ProductionApiSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsAnUnauthenticatedRequest() throws Exception {
        mvc.perform(get("/api/v1/products/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void readScopeCannotWrite() throws Exception {
        when(jwtDecoder.decode("read-token")).thenReturn(Jwt.withTokenValue("read-token")
                .header("alg", "RS256").subject("client").claim("scope", "backend.read").build());

        mvc.perform(get("/api/v1/products/1").header(HttpHeaders.AUTHORIZATION, "Bearer read-token"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/products").header(HttpHeaders.AUTHORIZATION, "Bearer read-token"))
                .andExpect(status().isForbidden());
    }
}
