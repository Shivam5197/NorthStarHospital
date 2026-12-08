package com.hospital.management.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/", "/login", "/register", "/forgot-password", "/reset-password",
                                "/css/**", "/js/**", "/images/**", "/favicon.svg",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/sim-gateway/**"
                        ).permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/payments/webhook").permitAll()
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/finance/**", "/api/finance/**").hasAnyRole("ACCOUNTANT", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/lab/**", "/api/lab/**").hasAnyRole("LAB_TECHNICIAN", "DOCTOR", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/radiology/**", "/api/radiology/**").hasAnyRole("RADIOLOGIST", "DOCTOR", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/pharmacy/**", "/api/pharmacy/**").hasAnyRole("PHARMACIST", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/nursing/**", "/api/nursing/**").hasAnyRole("NURSE", "DOCTOR", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/inventory/**", "/api/inventory/**").hasAnyRole("INVENTORY_MANAGER", "ADMIN", "SUPER_ADMIN", "PHARMACIST")
                        .requestMatchers("/emergency/**").hasAnyRole("DOCTOR", "NURSE", "RECEPTIONIST", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/theatre/**").hasAnyRole("DOCTOR", "ADMIN", "SUPER_ADMIN", "NURSE")
                        .requestMatchers("/my/**", "/api/my/**").hasRole("PATIENT")
                        .requestMatchers("/consult/**", "/api/doctor/**").hasRole("DOCTOR")
                        .requestMatchers("/staff/**").hasAnyRole("ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/beds/**", "/admissions/**").hasAnyRole("SUPER_ADMIN", "ADMIN", "RECEPTIONIST", "DOCTOR", "NURSE")
                        .requestMatchers("/reports/**").hasAnyRole("SUPER_ADMIN", "ADMIN", "ACCOUNTANT", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.POST, "/appointments/*/check-in").hasAnyRole("RECEPTIONIST", "ADMIN", "SUPER_ADMIN", "NURSE")
                        .requestMatchers(HttpMethod.POST, "/invoices").hasAnyRole("ACCOUNTANT", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/finance/**", "/insurance/**").hasAnyRole("ACCOUNTANT", "ADMIN", "SUPER_ADMIN")
                        .requestMatchers("/patients/new", "/doctors/new", "/departments/**").hasAnyRole("ADMIN", "SUPER_ADMIN", "RECEPTIONIST")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                new AntPathRequestMatcher("/api/**"))
                )
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .ignoringRequestMatchers("/api/payments/webhook", "/sim-gateway/**")
                )
                .sessionManagement(session -> {
                    session.sessionFixation(fix -> fix.migrateSession());
                    session.maximumSessions(4);
                });
        return http.build();
    }
}
