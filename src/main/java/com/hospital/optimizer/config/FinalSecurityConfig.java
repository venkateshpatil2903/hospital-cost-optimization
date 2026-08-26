package com.hospital.optimizer.config;

import com.hospital.optimizer.audit.AuditLog;
import com.hospital.optimizer.audit.AuditService;
import com.hospital.optimizer.service.impl.UserServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authentication.event.*;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Spring Security 6 configuration.
 *
 * Authentication flow:
 * 1. POST /auth/login → UsernamePasswordAuthenticationFilter
 * 2. DaoAuthenticationProvider → UserServiceImpl.loadUserByUsername()
 * 3. BCrypt(12) password comparison
 * 4. Success → session created → redirect /dashboard
 * 5. Failure → redirect /auth/login?error=true
 *
 * NOTE: Delete SecurityConfig.java and SecurityConfigV2.java — this is the canonical version.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
@RequiredArgsConstructor
@Slf4j
public class FinalSecurityConfig {

    private final UserServiceImpl userDetailsService;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/auth/**", "/css/**", "/js/**",
                    "/images/**", "/webjars/**", "/actuator/health"
                ).permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/auth/login")
                .loginProcessingUrl("/auth/login")
                .usernameParameter("username")
                .passwordParameter("password")
                .defaultSuccessUrl("/dashboard", true)
                .failureUrl("/auth/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/auth/logout"))
                .logoutSuccessUrl("/auth/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .sessionManagement(session -> session
                .maximumSessions(3)
                .maxSessionsPreventsLogin(false)
            )
            .rememberMe(rm -> rm
                .key("hospital-optimizer-rmb-secret-2025")
                .tokenValiditySeconds(7 * 24 * 60 * 60)
                .rememberMeParameter("remember-me")
                .userDetailsService(userDetailsService)
            )
            .exceptionHandling(ex -> ex.accessDeniedPage("/error/403"));

        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authProvider() {
        DaoAuthenticationProvider p = new DaoAuthenticationProvider();
        p.setUserDetailsService(userDetailsService);
        p.setPasswordEncoder(passwordEncoder);
        return p;
    }



    @Bean
    public AuthenticationManager authManager(AuthenticationConfiguration cfg) throws Exception {
        return cfg.getAuthenticationManager();
    }

    @Bean
    public ApplicationListener<AuthenticationSuccessEvent> loginSuccess() {
        return e -> auditService.log(e.getAuthentication().getName(),
                AuditLog.AuditAction.USER_LOGIN, "Login successful");
    }

    @Bean
    public ApplicationListener<AbstractAuthenticationFailureEvent> loginFailure() {
        return e -> auditService.log(e.getAuthentication().getName(),
                AuditLog.AuditAction.USER_LOGIN,
                "Login FAILED: " + e.getException().getMessage());
    }
}
