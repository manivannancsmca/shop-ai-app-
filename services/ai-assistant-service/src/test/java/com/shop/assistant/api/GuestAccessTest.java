package com.shop.assistant.api;

import com.shop.assistant.application.AllowanceService;
import com.shop.assistant.application.AssistantService;
import com.shop.assistant.application.AssistantSettings;
import com.shop.assistant.application.Customer;
import com.shop.assistant.application.RatingService;
import com.shop.assistant.application.SettingsService;
import com.shop.assistant.domain.Answer;
import com.shop.assistant.infrastructure.SecurityConfig;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** The real rules of SecurityConfig. A token here is only the name of a role. */
@SpringJUnitWebConfig(GuestAccessTest.Config.class)
class GuestAccessTest {

    private static final String CHAT = "8c1f0f5e-7f0e-4c55-9a53-0d8c6f1c2a11";

    @Autowired
    private AssistantService assistantService;

    private final MockMvc mockMvc;

    @Autowired
    GuestAccessTest(WebApplicationContext context, @Qualifier("springSecurityFilterChain") Filter security) {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(security).build();
    }

    @BeforeEach
    void kadaiAnswers() {
        reset(assistantService);
        when(assistantService.ask(any(), any(), any(), any())).thenReturn(Answer.withProducts("Hello", List.of()));
    }

    @ParameterizedTest
    @CsvSource({"'', 200", "CUSTOMER, 200", "ADMIN, 403", "SERVICE, 403", "expired, 401"})
    void guestsAndCustomersMayAsk(String token, int status) throws Exception {
        assertEquals(status, call(question(), token));
        assertEquals(status, call(get("/api/ai/usage/me"), token));
    }

    @ParameterizedTest
    @CsvSource({"'', 401", "CUSTOMER, 403", "ADMIN, 404"}) // 404: this test has no controller for admins
    void onlyAdminsMayAskAboutTheShop(String token, int status) throws Exception {
        assertEquals(status, call(post("/api/admin/assistant/questions"), token));
    }

    @Test
    void weKnowOnlyTheAddressOfAGuest() throws Exception {
        call(question().header("X-Guest-Address", "10.0.0.1"), "");
        verify(assistantService).ask(eq(Customer.guest("10.0.0.1")), eq(CHAT), eq("Do you have rice?"), any());

        call(delete("/api/ai/chats/" + CHAT), "");
        verify(assistantService).deleteChat("guest", CHAT);
    }

    @Test
    void aCustomerIsNeverAGuest() throws Exception {
        call(question().header("X-Guest-Address", "10.0.0.1"), "CUSTOMER");

        verify(assistantService).ask(eq(new Customer("user-1", "CUSTOMER")), any(), any(), any());
    }

    private MockHttpServletRequestBuilder question() {
        return post("/api/ai/chats/" + CHAT + "/messages").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\": \"Do you have rice?\"}");
    }

    private int call(MockHttpServletRequestBuilder request, String token) throws Exception {
        if (!token.isEmpty()) {
            request.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(request).andReturn().getResponse().getStatus();
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, AssistantController.class})
    static class Config {

        @Bean
        AssistantService assistantService() {
            return mock(AssistantService.class);
        }

        @Bean
        AllowanceService allowanceService() {
            return mock(AllowanceService.class);
        }

        @Bean
        RatingService ratingService() {
            return mock(RatingService.class);
        }

        @Bean
        SettingsService settingsService() {
            SettingsService settings = mock(SettingsService.class);
            when(settings.get()).thenReturn(new AssistantSettings(true, true, true, true, 1000));
            return settings;
        }

        @Bean
        JsonMapper jsonMapper() {
            return JsonMapper.builder().build();
        }

        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                if (token.equals("expired")) {
                    throw new BadJwtException("The token is too old");
                }
                return Jwt.withTokenValue(token).header("alg", "none").subject("user-1").claim("roles", List.of(token)).build();
            };
        }

        /** Spring Boot makes this one from application.yml. */
        @Bean
        JwtAuthenticationConverter roles() {
            JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
            roles.setAuthoritiesClaimName("roles");
            roles.setAuthorityPrefix("ROLE_");
            JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
            converter.setJwtGrantedAuthoritiesConverter(roles);
            return converter;
        }
    }
}
