package es.araujo.checktrans.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.araujo.checktrans.dto.ApiErrorDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiRequestExceptionResolver implements HandlerExceptionResolver {

    private static final String API = "/api/";

    private final ObjectMapper objectMapper;

    public ApiRequestExceptionResolver(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public ModelAndView resolveException(HttpServletRequest request, HttpServletResponse response, Object handler,
                                         Exception ex) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (!(path + "/").startsWith(API)) {
            return null;
        }
        if (ex instanceof NoResourceFoundException) {
            return reject(response, HttpStatus.NOT_FOUND, "Esta direcci\u00f3n no existe en la API");
        }
        if (ex instanceof HttpRequestMethodNotSupportedException method) {
            String supported = method.getSupportedMethods() == null ? ""
                    : String.join(", ", method.getSupportedMethods());
            response.setHeader(HttpHeaders.ALLOW, supported);
            return reject(response, HttpStatus.METHOD_NOT_ALLOWED,
                    "Esta direcci\u00f3n no admite " + method.getMethod() + ". Use " + supported);
        }
        if (ex instanceof HttpMediaTypeNotAcceptableException acceptable) {
            return reject(response, HttpStatus.NOT_ACCEPTABLE, "Esta direcci\u00f3n solo responde con "
                    + (acceptable.getSupportedMediaTypes().contains(MediaType.IMAGE_JPEG)
                    ? MediaType.IMAGE_JPEG_VALUE
                    : MediaType.APPLICATION_JSON_VALUE));
        }
        return null;
    }

    private ModelAndView reject(HttpServletResponse response, HttpStatus status, String message) {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        try {
            objectMapper.writeValue(response.getOutputStream(), new ApiErrorDTO(message, Map.of()));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return new ModelAndView();
    }
}
