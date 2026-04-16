package com.middleware.jwt.service;

import com.middleware.jwt.config.JwtSecurityProperties;
import com.middleware.jwt.model.SecurityRule;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecurityRuleServiceTest {

    @Test
    void expandsVersionedPatternsAndMergesLegacyAliases() {
        JwtSecurityProperties properties = new JwtSecurityProperties();
        properties.setApiVersions(List.of("v1", "v2"));
        properties.setUnsecuredUrls(List.of("/health"));
        properties.setPermitAll(List.of("/docs/**"));
        properties.setSecuredUrls(List.of("/api/{version}/orders/**"));
        properties.setAuthenticated(List.of("/admin/**"));

        SecurityRuleService service = new SecurityRuleService(properties);

        List<SecurityRule> rules = service.getRules();

        assertEquals(List.of(
                new SecurityRule("/health", "*", "PERMIT_ALL"),
                new SecurityRule("/docs/**", "*", "PERMIT_ALL"),
                new SecurityRule("/api/v1/orders/**", "*", "AUTHENTICATED"),
                new SecurityRule("/api/v2/orders/**", "*", "AUTHENTICATED"),
                new SecurityRule("/admin/**", "*", "AUTHENTICATED")
        ), rules);
    }
}
