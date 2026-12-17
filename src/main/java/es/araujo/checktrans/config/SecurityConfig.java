package es.araujo.checktrans.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.araujo.checktrans.domain.enums.UserRole;
import es.araujo.checktrans.dto.ApiErrorDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = UserRole.ADMIN.name();
    private static final String INSPECTOR = UserRole.INSPECTOR.name();
    private static final String VIEWER = UserRole.VIEWER.name();
    private static final String LOGIN = "/login";
    private static final String EXPIRED = "/login?expired";

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http,
                                              ChecktransProperties properties,
                                              ObjectMapper objectMapper) throws Exception {
        http.securityMatcher("/api/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().hasRole("API"))
                .addFilterBefore(new ApiKeyFilter(properties.getApi().getKey()),
                        UsernamePasswordAuthenticationFilter.class)
                .sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .requestCache(RequestCacheConfigurer::disable)
                .csrf(CsrfConfigurer::disable)
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, exception) ->
                        rejectApiRequest(response, objectMapper)));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SessionRegistry sessionRegistry,
                                                   @Value("${spring.h2.console.enabled:false}") boolean h2Console)
            throws Exception {
        List<String> open = new ArrayList<>(List.of(LOGIN, "/css/**", "/js/**", "/webjars/**", "/images/**",
                "/favicon.ico", "/error", "/actuator/health", "/actuator/health/**"));
        if (h2Console) {
            open.add("/h2-console/**");
            http.csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"));
            http.headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin));
        }
        http.authorizeHttpRequests(requests -> requests
                        .requestMatchers("/api-docs", "/api-docs/**", "/webjars/swagger-ui/**").hasRole(ADMIN)
                        .requestMatchers(open.toArray(String[]::new)).permitAll()
                        .requestMatchers("/users/**", "/demo-ui", "/templates/new", "/templates/*/edit",
                                "/checklists/new", "/checklists/from-template/*", "/checklists/*/edit",
                                "/checklists/*/pdf-layout", "/checklists/*/pdf-layout/**",
                                "/builder", "/builder/**")
                        .hasRole(ADMIN)
                        .requestMatchers("/dashboard", "/dashboard/**").hasAnyRole(ADMIN, VIEWER)
                        .requestMatchers(HttpMethod.POST, "/executions/start/*",
                                "/executions/*/inspections/*/save", "/executions/*/inspections/*/complete",
                                "/executions/*/reopen", "/executions/*/inspections/*/items/*/photo",
                                "/executions/*/inspections/*/items/*/photo/delete",
                                "/executions/*/inspections/*/items/*/location",
                                "/executions/*/inspections/*/items/*/location/delete")
                        .hasAnyRole(ADMIN, INSPECTOR)
                        .requestMatchers(HttpMethod.GET, "/**").authenticated()
                        .requestMatchers(HttpMethod.HEAD, "/**").authenticated()
                        .anyRequest().hasRole(ADMIN))
                .formLogin(login -> login.loginPage(LOGIN).permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .exceptionHandling(errors -> errors.accessDeniedHandler(expiredSessionHandler()))
                .sessionManagement(sessions -> sessions.maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl(EXPIRED));
        return http.build();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    private AccessDeniedHandler expiredSessionHandler() {
        AccessDeniedHandler forbidden = new AccessDeniedHandlerImpl();
        return (request, response, exception) -> {
            if (exception instanceof CsrfException && request.getUserPrincipal() == null) {
                redirectToLogin(request, response);
            } else {
                forbidden.handle(request, response, exception);
            }
        };
    }

    private void rejectApiRequest(HttpServletResponse response, ObjectMapper objectMapper) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(),
                new ApiErrorDTO("Falta la clave de la API o no es v\u00e1lida", Map.of()));
    }

    private void redirectToLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + EXPIRED);
    }
}
