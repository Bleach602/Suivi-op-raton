package com.suivi.operations.config;

import com.suivi.operations.service.AttemptLimitService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    AuthenticationFailureHandler authenticationFailureHandler(AttemptLimitService attemptLimitService) {
        return (request, response, exception) -> {
            var delay = attemptLimitService.registerFailure(
                    "login", TrackingAttemptFilter.loginIdentity(request),
                    TrackingAttemptFilter.LOGIN_DELAYS);

            long seconds = Math.max(1, (delay.toMillis() + 999) / 1000);
            String redirect = request.getContextPath()
                    + (delay.isZero() ? "/tracking?error"
                    : "/tracking?locked&loginWait=" + seconds);
            response.sendRedirect(redirect);
        };
    }

    @Bean
    AuthenticationSuccessHandler authenticationSuccessHandler(AttemptLimitService attemptLimitService) {
        return (request, response, authentication) -> {
            attemptLimitService.registerSuccess(
                    "login", TrackingAttemptFilter.loginIdentity(request));

            boolean admin = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
            boolean systemAdmin = authentication.getAuthorities().stream()
                    .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN_SYSTEME"));

            if (admin) {
                response.sendRedirect(request.getContextPath() + "/admin");
            } else if (systemAdmin) {
                response.sendRedirect(request.getContextPath() + "/admin-systeme");
            } else {
                response.sendRedirect(request.getContextPath() + "/tracking?accessDenied");
            }
        };
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AttemptLimitService attemptLimitService,
            AuthenticationFailureHandler authenticationFailureHandler,
            AuthenticationSuccessHandler authenticationSuccessHandler) throws Exception {

        http
                .addFilterBefore(new TrackingAttemptFilter(attemptLimitService),
                        UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/", "/tracking", "/tracking/verify", "/tracking/result/**",
                                "/tracking/result/swift", "/css/**", "/js/**", "/img/**",
                                "/favicon.ico", "/error"
                        ).permitAll()
                        .requestMatchers("/admin-systeme/**").hasRole("ADMIN_SYSTEME")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().permitAll()
                )
                .formLogin(form -> form
                        .loginPage("/tracking")
                        .loginProcessingUrl("/login")
                        .failureHandler(authenticationFailureHandler)
                        .successHandler(authenticationSuccessHandler)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/tracking?logout")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                );

        return http.build();
    }
}
