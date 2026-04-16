package com.middleware.jwt.config;

import com.middleware.jwt.filter.JwtAuthenticationFilter;
import com.middleware.jwt.model.SecurityRule;
import com.middleware.jwt.service.JwtUtil;
import com.middleware.jwt.service.SecurityRuleService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.Optional;

@AutoConfiguration
@ConditionalOnClass({HttpSecurity.class, SecurityFilterChain.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(JwtSecurityProperties.class)
public class SecurityConfig {

    @Bean
    @ConditionalOnMissingBean
    public JwtUtil jwtUtil(JwtSecurityProperties properties) {
        return new JwtUtil(properties.getSecret(), properties.getIssuer());
    }

    @Bean
    @ConditionalOnMissingBean
    public SecurityRuleService securityRuleService(JwtSecurityProperties properties) {
        return new SecurityRuleService(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtUtil jwtUtil) {
        return new JwtAuthenticationFilter(jwtUtil);
    }

    /**
     * Auto-configured {@link SecurityFilterChain}.
     *
     * <p>CORS: if the consuming application exposes a {@link CorsConfigurationSource} bean,
     * it is automatically wired into the filter chain so that pre-flight OPTIONS requests
     * are handled and the correct {@code Access-Control-*} headers are added to every
     * cross-origin response.  Without this, browsers would silently drop requests from
     * origins that differ from the API's host even though a source bean is registered.
     *
     * <p>URL authorization rules are driven entirely by {@code jwt.*} properties in
     * the consuming application's {@code application.properties} / {@code application.yml}.
     */
    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           JwtAuthenticationFilter filter,
                                           SecurityRuleService ruleService,
                                           Optional<CorsConfigurationSource> corsSource) throws Exception {

        http.csrf(csrf -> csrf.disable());

        // Wire CORS when the consuming application provides a CorsConfigurationSource bean.
        // This is required for browsers to accept cross-origin responses from protected
        // endpoints and to allow pre-flight OPTIONS requests to succeed without a JWT.
        if (corsSource.isPresent()) {
            http.cors(cors -> cors.configurationSource(corsSource.get()));
        }

        http.authorizeHttpRequests(auth -> {
            for (SecurityRule rule : ruleService.getRules()) {
                var matcher = auth.requestMatchers(rule.pattern());

                switch (rule.access()) {
                    case "PERMIT_ALL" -> matcher.permitAll();
                    case "AUTHENTICATED" -> matcher.authenticated();
                    default -> {
                        if (rule.access().startsWith("ROLE_")) {
                            matcher.hasRole(rule.access().replace("ROLE_", ""));
                        }
                    }
                }
            }
            // Deny-all by default: any URL not explicitly listed in jwt.unsecured-urls or
            // jwt.secured-urls is BLOCKED.  Fail-secure is mandatory for a security library —
            // a misconfigured consuming app must be locked down, not wide open.
            auth.anyRequest().denyAll();
        });

        http.addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}