
package com.infrastructure.monitoring;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .authorizeHttpRequests(auth -> auth

                // Public pages, registration and department list
                .requestMatchers(
                    "/",
                    "/index.html",
                    "/login.html",
                    "/citizen-register.html",
                    "/admin-register.html",
                    "/api/auth/**",
                    "/api/departments",
                    "/api/departments/**",
                    "/uploads/**"
                ).permitAll()

                // Public static resources
                .requestMatchers(
                    "/css/**",
                    "/js/**",
                    "/images/**"
                ).permitAll()

                // Super Admin
                .requestMatchers(
                    "/super-admin.html",
                    "/super-admin/**",
                    "/api/super-admin/**"
                ).hasRole("SUPER_ADMIN")

                // Department Admin
                .requestMatchers(
                    "/admin.html",
                    "/admin/**",
                    "/api/admin/**"
                ).hasRole("ADMIN")

                // Citizen pages
                .requestMatchers(
                    "/citizen/**"
                ).hasRole("CITIZEN")

                // Existing GET API access
                .requestMatchers(HttpMethod.GET,
                    "/api/assets/**",
                    "/api/issues/**"
                ).permitAll()

                // Everything else requires authentication
                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/login")
                .usernameParameter("username")
                .passwordParameter("password")

                .successHandler((request, response, authentication) -> {

                    boolean isSuperAdmin = authentication.getAuthorities()
                        .stream()
                        .anyMatch(a -> a.getAuthority()
                            .equals("ROLE_SUPER_ADMIN"));

                    boolean isAdmin = authentication.getAuthorities()
                        .stream()
                        .anyMatch(a -> a.getAuthority()
                            .equals("ROLE_ADMIN"));

                    if (isSuperAdmin) {
                        response.sendRedirect("/super-admin.html");
                    } else if (isAdmin) {
                        response.sendRedirect("/admin.html");
                    } else {
                        response.sendRedirect("/index.html");
                    }
                })

                .failureUrl("/login.html?error=true")
                .permitAll()
            )

            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login.html?logout=true")
            )

            .httpBasic(Customizer.withDefaults());

        return http.build();
    }
}
