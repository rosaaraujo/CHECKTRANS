package es.araujo.checktrans.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class ApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-API-Key";

    private static final int MIN_LENGTH = 32;
    private static final Logger log = LoggerFactory.getLogger(ApiKeyFilter.class);

    private final byte[] apiKey;

    public ApiKeyFilter(String apiKey) {
        boolean valid = apiKey != null && apiKey.strip().length() >= MIN_LENGTH;
        this.apiKey = valid ? apiKey.strip().getBytes(StandardCharsets.UTF_8) : null;
        if (!valid) {
            log.warn("La API est\u00e1 cerrada: defina CHECKTRANS_API_KEY con al menos {} caracteres.", MIN_LENGTH);
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (matches(request.getHeader(HEADER))) {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated("api", null,
                    AuthorityUtils.createAuthorityList("ROLE_API")));
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }

    private boolean matches(String sent) {
        return apiKey != null && sent != null
                && MessageDigest.isEqual(apiKey, sent.getBytes(StandardCharsets.UTF_8));
    }
}
