package com.middleware.jwt.service;

import com.middleware.jwt.config.JwtSecurityProperties;
import com.middleware.jwt.model.SecurityRule;

import java.util.ArrayList;
import java.util.List;

public class SecurityRuleService {
    private static final String VERSION_PLACEHOLDER = "{version}";

    private final JwtSecurityProperties properties;

    public SecurityRuleService(JwtSecurityProperties properties) {
        this.properties = properties;
    }

    public List<SecurityRule> getRules() {
        List<SecurityRule> rules = new ArrayList<>();
        addRules(rules, properties.getEffectiveUnsecuredUrls(), "PERMIT_ALL");
        addRules(rules, properties.getEffectiveSecuredUrls(), "AUTHENTICATED");
        return rules;
    }

    private void addRules(List<SecurityRule> rules, List<String> patterns, String access) {
        for (String pattern : patterns) {
            if (pattern.contains(VERSION_PLACEHOLDER) && !properties.getApiVersions().isEmpty()) {
                for (String version : properties.getApiVersions()) {
                    rules.add(new SecurityRule(pattern.replace(VERSION_PLACEHOLDER, version), "*", access));
                }
                continue;
            }
            rules.add(new SecurityRule(pattern, "*", access));
        }
    }
}