package ar.uba.fi.ingsoft1.product_example.config.security;

import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity(debug = false)
@EnableMethodSecurity
public class SecurityConfig {

    public static final String[] PUBLIC_ENDPOINTS = {
        "/users", "/sessions", "/users/forgot-password", "/users/reset-password",
    };

    private final JwtAuthenticationProvider jwtAuthenticationProvider;

    @Autowired
    SecurityConfig(JwtService jwtService, UserRepository userRepository) {
        this.jwtAuthenticationProvider = new JwtAuthenticationProvider(jwtService, userRepository);
    }

    @Bean
    AuthenticationManager authenticationManager() {
        return new ProviderManager(jwtAuthenticationProvider);
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationManager authenticationManager,
            ApiAuthenticationEntryPoint authenticationEntryPoint,
            ApiAccessDeniedHandler accessDeniedHandler)
            throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.requestMatchers("/error")
                        .permitAll()
                        .requestMatchers("/swagger-ui/**")
                        .permitAll()
                        .requestMatchers("/v3/api-docs/**")
                        .permitAll()
                        .requestMatchers("/actuator/health/**")
                        .permitAll()
                        .requestMatchers(PUBLIC_ENDPOINTS)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/groups/invitations/**")
                        .permitAll()
                        .requestMatchers("/groups/**")
                        .authenticated()
                        .requestMatchers("/tasks/**")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/submissions/*/evidence/**")
                        .authenticated()
                        .requestMatchers("/submissions/**")
                        .authenticated()
                        .requestMatchers(HttpMethod.POST, "/brands")
                        .hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.POST, "/products")
                        .hasRole(UserRole.ADMIN.toString())
                        .requestMatchers(HttpMethod.DELETE, "/products/**")
                        .hasRole(UserRole.ADMIN.toString())
                        .requestMatchers("/users/**")
                        .authenticated()
                        .requestMatchers("/brands/**")
                        .authenticated()
                        .requestMatchers("/products/**")
                        .authenticated()
                        .requestMatchers("/user")
                        .authenticated()
                        .requestMatchers("/users/**")
                        .authenticated()
                        .requestMatchers("/activities/**")
                        .authenticated()
                        .anyRequest()
                        .denyAll())
                .sessionManagement(
                        sessionManager -> sessionManager.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .oauth2ResourceServer(resourceServer -> resourceServer
                        .authenticationManagerResolver(request -> authenticationManager)
                        .authenticationEntryPoint(authenticationEntryPoint))
                .build();
    }

    @Bean
    ApiAuthenticationEntryPoint apiAuthenticationEntryPoint() {
        return new ApiAuthenticationEntryPoint();
    }

    @Bean
    ApiAccessDeniedHandler apiAccessDeniedHandler() {
        return new ApiAccessDeniedHandler();
    }

    @Bean
    UrlBasedCorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of("*"));
        configuration.setAllowedMethods(List.of("*"));
        configuration.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
