package es.araujo.checktrans.exception;

import com.fasterxml.jackson.databind.JsonMappingException;
import es.araujo.checktrans.controller.ChecklistApiController;
import es.araujo.checktrans.controller.ExecutionApiController;
import es.araujo.checktrans.controller.ImportController;
import es.araujo.checktrans.controller.TemplateApiController;
import es.araujo.checktrans.dto.ApiErrorDTO;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice(assignableTypes = {ImportController.class, ExecutionApiController.class,
        TemplateApiController.class, ChecklistApiController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String INVALID_DATA = "Hay datos no v\u00e1lidos";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorDTO> handleInvalidFields(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return response(HttpStatus.BAD_REQUEST, INVALID_DATA, errors);
    }

    @ExceptionHandler(TemplateContentException.class)
    public ResponseEntity<ApiErrorDTO> handleInvalidContent(TemplateContentException ex) {
        return response(HttpStatus.BAD_REQUEST, INVALID_DATA, ex.getErrors());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorDTO> handleUnreadableJson(HttpMessageNotReadableException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (ex.getCause() instanceof JsonMappingException mapping && !mapping.getPath().isEmpty()) {
            errors.put(path(mapping), "Campo desconocido o con un valor de tipo incorrecto");
        }
        return response(HttpStatus.BAD_REQUEST, "El JSON no se puede leer", errors);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorDTO> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        String expected = ex.getSupportedMediaTypes().contains(MediaType.IMAGE_JPEG)
                ? MediaType.IMAGE_JPEG_VALUE
                : MediaType.APPLICATION_JSON_VALUE;
        return response(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Env\u00ede el contenido como " + expected, Map.of());
    }

    @ExceptionHandler(InspectionRejectedException.class)
    public ResponseEntity<ApiErrorDTO> handleRejected(InspectionRejectedException ex) {
        return response(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorDTO> handleMissingParameter(MissingServletRequestParameterException ex) {
        return response(HttpStatus.BAD_REQUEST, "Falta el par\u00e1metro '" + ex.getParameterName() + "'", Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return response(HttpStatus.BAD_REQUEST, "El valor de '" + ex.getName() + "' no es v\u00e1lido", Map.of());
    }

    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ApiErrorDTO> handleInvalidParameter(InvalidParameterException ex) {
        return response(HttpStatus.BAD_REQUEST, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorDTO> handleNotFound(ResourceNotFoundException ex) {
        return response(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
    }

    @ExceptionHandler({ExecutionClosedException.class, ExecutionConflictException.class})
    public ResponseEntity<ApiErrorDTO> handleConflict(RuntimeException ex) {
        return response(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(DuplicateCodeException.class)
    public ResponseEntity<ApiErrorDTO> handleDuplicateCode(DuplicateCodeException ex) {
        return response(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorDTO> handleGeneral(Exception ex) {
        log.error("Unexpected error", ex);
        return response(HttpStatus.INTERNAL_SERVER_ERROR, "Ha ocurrido un error inesperado", Map.of());
    }

    private static String path(JsonMappingException ex) {
        StringBuilder path = new StringBuilder();
        for (JsonMappingException.Reference reference : ex.getPath()) {
            if (reference.getFieldName() == null) {
                path.append('[').append(reference.getIndex()).append(']');
            } else {
                path.append(path.isEmpty() ? "" : ".").append(reference.getFieldName());
            }
        }
        return path.toString();
    }

    private static ResponseEntity<ApiErrorDTO> response(HttpStatus status, String message,
                                                        Map<String, String> errors) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(new ApiErrorDTO(message, errors));
    }
}
