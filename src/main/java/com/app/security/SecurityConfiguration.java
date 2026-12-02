package com.app.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

import com.app.entity.Account;
import com.app.service.AccountService;
import com.app.service.AuthorityService;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {

    @Autowired
    CustomUserDetailsService customUserDetailsService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/order/**", "/cart/**").authenticated();
                    auth.requestMatchers("/admin/**").hasAnyRole("STAF", "ADMIN");
                    auth.requestMatchers("/rest/authorities").hasRole("ADMIN");
                    auth.requestMatchers(org.springframework.http.HttpMethod.DELETE, "/rest/**")
                            .hasAnyRole("STAF", "ADMIN", "DIRE");
                    auth.anyRequest().permitAll();
                })
                .formLogin(login -> login
                        .loginPage("/login/form")
                        .loginProcessingUrl("/login")
                        .successHandler((request, response, authentication) -> {
                            boolean isAdmin = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_STAF"));
                            if (isAdmin) {
                                response.sendRedirect("/admin/index.html");
                            } else {
                                response.sendRedirect("/");
                            }
                        })
                        .failureUrl("/login/error")
                        .usernameParameter("username")
                        .passwordParameter("password"))
                .rememberMe(remember -> remember
                        .key("uniqueAndSecret")
                        .tokenValiditySeconds(86400 * 30) // 30 ngày
                        .userDetailsService(customUserDetailsService)
                        .alwaysRemember(true))
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/logout/success"))
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/unauthoried"));
        return http.build();
    }
    @Bean
    public AuthenticationManager authenticationManager(HttpSecurity http, PasswordEncoder encoder) throws Exception {
        return http.getSharedObject(AuthenticationManagerBuilder.class)
                .userDetailsService(customUserDetailsService)
                .passwordEncoder(encoder)
                .and()
                .build();
    }
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
