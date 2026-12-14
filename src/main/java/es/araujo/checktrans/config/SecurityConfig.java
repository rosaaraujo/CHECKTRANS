package es.araujo.checktrans.config;

import es.araujo.checktrans.domain.enums.UserRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ADMIN = UserRole.ADMIN.name();
    private static final String INSPECTOR = UserRole.INSPECTOR.name();
    private static final String LOGIN = "/login";
    private static final String EXPIRED = "/login?expired";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   SessionRegistry sessionRegistry,
                                                   @Value("${spring.h2.console.enabled:false}") boolean h2Console)
            throws Exception {
        List<String> open = new ArrayList<>(List.of(LOGIN, "/css/**", "/js/**", "/webjars/**", "/images/**",
                "/favicon.ico", "/error", "/api/**", "/actuator/health", "/actuator/health/**"));
        List<String> withoutCsrf = new ArrayList<>(List.of("/api/**"));
        if (h2Console) {
            open.add("/h2-console/**");
            withoutCsrf.add("/h2-console/**");
            http.headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin));
        }
        http.authorizeHttpRequests(requests -> requests
                        .requestMatchers(open.toArray(String[]::new)).permitAll()
                        .requestMatchers("/users/**", "/demo-ui", "/templates/new", "/templates/*/edit",
                                "/checklists/new", "/checklists/from-template/*", "/checklists/*/edit")
                        .hasRole(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/executions/start/*",
                                "/executions/*/inspections/*/save", "/executions/*/inspections/*/complete",
                                "/executions/*/reopen")
                        .hasAnyRole(ADMIN, INSPECTOR)
                        .requestMatchers(HttpMethod.GET, "/**").authenticated()
                        .requestMatchers(HttpMethod.HEAD, "/**").authenticated()
                        .anyRequest().hasRole(ADMIN))
                .csrf(csrf -> csrf.ignoringRequestMatchers(withoutCsrf.toArray(String[]::new)))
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

    private void redirectToLogin(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + EXPIRED);
    }
}
