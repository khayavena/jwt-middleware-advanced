package com.middleware.jwt.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@ConfigurationProperties(prefix = "jwt")
public class JwtSecurityProperties {
    private String secret;
    private String issuer;
    private List<String> apiVersions = new ArrayList<>();
    private List<String> unsecuredUrls = new ArrayList<>();
    private List<String> securedUrls = new ArrayList<>();
    private List<String> permitAll = new ArrayList<>();
    private List<String> authenticated = new ArrayList<>();

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public List<String> getApiVersions() {
        return apiVersions;
    }

    public void setApiVersions(List<String> apiVersions) {
        this.apiVersions = apiVersions;
    }

    public List<String> getUnsecuredUrls() {
        return unsecuredUrls;
    }

    public void setUnsecuredUrls(List<String> unsecuredUrls) {
        this.unsecuredUrls = unsecuredUrls;
    }

    public List<String> getSecuredUrls() {
        return securedUrls;
    }

    public void setSecuredUrls(List<String> securedUrls) {
        this.securedUrls = securedUrls;
    }

    public List<String> getPermitAll() {
        return permitAll;
    }

    public void setPermitAll(List<String> permitAll) {
        this.permitAll = permitAll;
    }

    public List<String> getAuthenticated() {
        return authenticated;
    }

    public void setAuthenticated(List<String> authenticated) {
        this.authenticated = authenticated;
    }

    public List<String> getEffectiveUnsecuredUrls() {
        return merge(unsecuredUrls, permitAll);
    }

    public List<String> getEffectiveSecuredUrls() {
        return merge(securedUrls, authenticated);
    }

    private List<String> merge(List<String> primary, List<String> fallback) {
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        merged.addAll(primary);
        merged.addAll(fallback);
        return new ArrayList<>(merged);
    }
}

