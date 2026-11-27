package com.mortgage.pricing;

import java.util.List;
import java.util.Map;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

        @Bean
        public SecurityFilterChain securityFilterChain(HttpSecurity http)
                        throws Exception {

                http.oauth2ResourceServer(oauth2 -> oauth2.jwt(
                                jwt -> jwt.jwtAuthenticationConverter(
                                                jwtAuthenticationConverter())));

                http.authorizeHttpRequests(auth -> auth

                                .dispatcherTypeMatchers(DispatcherType.ERROR)
                                .permitAll()

                                .requestMatchers(HttpMethod.GET,
                                                "/index.html",
                                                "/style.css",
                                                "/app.js")
                                .permitAll()

                                .requestMatchers(HttpMethod.GET,
                                                "/mortgage-applications",
                                                "/mortgage-applications/*/approved-discount",
                                                "/pricing-exceptions",
                                                "/pricing-exceptions/*",
                                                "/pricing-exceptions/*/revisions")
                                .hasAnyRole("MANAGER", "REVIEWER")

                                .requestMatchers(HttpMethod.POST,
                                                "/pricing-exceptions",
                                                "/pricing-exceptions/*/submit",
                                                "/pricing-exceptions/*/revise")
                                .hasRole("MANAGER")

                                .requestMatchers(HttpMethod.POST,
                                                "/pricing-exceptions/*/approve",
                                                "/pricing-exceptions/*/decline")
                                .hasRole("REVIEWER")
                                .requestMatchers(HttpMethod.POST, "/pricing-assessments")
                                .hasAnyRole("MANAGER", "REVIEWER")

                                .anyRequest().denyAll());

                http.sessionManagement(session -> session
                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS));

                http.csrf(csrf -> csrf.disable());

                return http.build();
        }

        @Bean
        public JwtAuthenticationConverter jwtAuthenticationConverter() {

                JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

                converter.setJwtGrantedAuthoritiesConverter(jwt -> {

                        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");

                        if (realmAccess == null) {
                                return List.of();
                        }

                        Object roles = realmAccess.get("roles");

                        if (!(roles instanceof List<?> roleList)) {
                                return List.of();
                        }

                        return roleList.stream()
                                        .filter(role -> role instanceof String)
                                        .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role))
                                        .toList();
                });

                converter.setPrincipalClaimName("preferred_username");

                return converter;
        }
}