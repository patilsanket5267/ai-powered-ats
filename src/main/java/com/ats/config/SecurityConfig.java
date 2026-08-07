package com.ats.config;

import com.ats.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()

                // --- Candidates: specific rules BEFORE the general /api/candidates/** rule ---
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/candidates/*/resume")
                        .hasAnyRole("CANDIDATE", "RECRUITER")
                .requestMatchers("/api/candidates/**").hasRole("CANDIDATE")

                // --- Jobs: specific rules BEFORE the general public GET wildcard ---
                .requestMatchers("/api/jobs/mine").hasRole("RECRUITER")
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/jobs", "/api/jobs/*").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/jobs").hasRole("RECRUITER")
                .requestMatchers(org.springframework.http.HttpMethod.PUT, "/api/jobs/*").hasRole("RECRUITER")
                .requestMatchers(org.springframework.http.HttpMethod.DELETE, "/api/jobs/*").hasRole("RECRUITER")

                .requestMatchers("/api/analytics/recruiter").hasRole("RECRUITER")
                .requestMatchers("/api/recruiters/**").hasRole("RECRUITER")
                .requestMatchers("/api/saved-jobs/**").hasRole("CANDIDATE")

                // --- Applications ---
                .requestMatchers("/api/applications/apply/**").hasRole("CANDIDATE")
                .requestMatchers("/api/applications/mine").hasRole("CANDIDATE")
                .requestMatchers("/api/applications/job/**").hasAnyRole("RECRUITER", "ADMIN")
                .requestMatchers("/api/applications/*/status").hasAnyRole("RECRUITER", "ADMIN")

                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
