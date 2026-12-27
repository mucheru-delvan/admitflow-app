package com.admitflow.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health/**", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/institutions/*/courses").permitAll()
                // Applicant side: the service checks staff login OR the applicant's access code.
                .requestMatchers(HttpMethod.POST, "/api/v1/applications").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/applications/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/applications/*/documents").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/applications/*/documents/*/content").permitAll()
                // Staff side: only these roles may verify or reject (BRD is silent; to be confirmed with the client).
                .requestMatchers(HttpMethod.POST, "/api/v1/applications/*/documents/*/verify")
                    .hasAnyRole("ADMINISTRATOR", "COUNSELLOR", "ACADEMIC")
                .anyRequest().authenticated())
            .httpBasic(Customizer.withDefaults());
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
