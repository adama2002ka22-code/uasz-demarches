package sn.uasz.demarches;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import sn.uasz.demarches.security.JwtAuthFilter;

import java.util.List;

@Configuration
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Value("${app.cors.allowed-origin}")
    private String allowedOrigin;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .headers(h -> h.frameOptions(f -> f.sameOrigin()))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(a -> a
                .dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.FORWARD).permitAll()
                .requestMatchers("/error").permitAll()
                // Frontend Angular embarqué (mode déploiement tout-en-un)
                .requestMatchers(HttpMethod.GET,
                        "/", "/index.html", "/favicon.ico",
                        "/*.js", "/*.css", "/*.png", "/*.jpg", "/*.svg", "/*.woff2",
                        "/images/**", "/assets/**",
                        "/accueil", "/login", "/inscription", "/verifier", "/verifier/**",
                        "/guichet", "/assistant", "/etudiant", "/etudiant/**", "/agent", "/admin"
                ).permitAll()
                // API publique & IA
                .requestMatchers("/api/auth/**", "/api/catalogue/**", "/api/public/**", "/h2-console/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/ia/orienter", "/api/ia/chat").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/ia/metriques", "/api/ia/seuil", "/api/ia/connaissances", "/api/ia/estimer-delai").permitAll()
                .requestMatchers("/api/ia/pilotage", "/api/ia/seuil", "/api/ia/connaissances/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/iot/etat").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/iot/mesures").permitAll()
                .requestMatchers("/api/iot/tickets/appeler", "/api/iot/simuler").hasAnyRole("AGENT", "ADMIN")
                .requestMatchers("/api/dossiers/**").hasRole("ETUDIANT")
                .requestMatchers("/api/agent/**").hasAnyRole("AGENT", "ADMIN")
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOriginPatterns(List.of(allowedOrigin, "http://localhost:*", "http://127.0.0.1:*"));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", c);
        return source;
    }
}
