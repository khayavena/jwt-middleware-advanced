package com.middleware.jwt.filter;

import com.middleware.jwt.service.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            try {
                String token = header.substring(7);
                Claims claims = jwtUtil.parse(token);

                var auth = new UsernamePasswordAuthenticationToken(
                        jwtUtil.getUserId(claims),   // principal = userId (not email/subject)
                        null,
                        extractAuthorities(claims)   // roles from "roles" claim, never empty
                );

                SecurityContextHolder.getContext().setAuthentication(auth);

            } catch (Exception e) {
                // Never leak why validation failed — all token errors are 401
                SecurityContextHolder.clearContext();
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        }

        chain.doFilter(request, response);
    }

    /**
     * Extracts granted authorities from the {@code "roles"} claim.
     *
     * <p>auth-pulse-service embeds roles as a JSON array, e.g. {@code ["ROLE_USER","ROLE_ADMIN"]}.
     * If the claim is absent the authenticated principal gets no roles (but is still authenticated),
     * which is correct behaviour — {@code isAuthenticated()} checks still pass, only
     * {@code hasRole()} checks fail.
     */
    @SuppressWarnings("unchecked")
    private Collection<GrantedAuthority> extractAuthorities(Claims claims) {
        Object rolesClaim = claims.get("roles");
        if (rolesClaim instanceof List<?> rolesList) {
            return rolesList.stream()
                    .map(Object::toString)
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(
                            role.startsWith("ROLE_") ? role : "ROLE_" + role))
                    .collect(Collectors.toList());
        }
        // No roles claim — authenticated but with no granted authorities
        return Collections.emptyList();
    }
}