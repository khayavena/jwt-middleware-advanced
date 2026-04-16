package com.middleware.jwt.model;

public record SecurityRule(String pattern, String method, String access) {}