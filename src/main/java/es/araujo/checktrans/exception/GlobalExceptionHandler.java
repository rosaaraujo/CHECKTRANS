package es.araujo.checktrans.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleResourceNotFound(ResourceNotFoundException ex, Model model) {
        log.warn("Resource not found: {}", ex.getMessage());
        model.addAttribute("error", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleUnknownUrl(NoResourceFoundException ex, Model model) {
        log.warn("Unknown URL: {}", ex.getResourcePath());
        model.addAttribute("error", "La p\u00e1gina solicitada no existe");
        return "error/404";
    }

    @ExceptionHandler(DuplicateCodeException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleDuplicateCode(DuplicateCodeException ex, Model model) {
        log.warn("Duplicate code: {}", ex.getMessage());
        model.addAttribute("error", ex.getMessage());
        return "error/409";
    }

    @ExceptionHandler(InactiveVersionException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleInactiveVersion(InactiveVersionException ex, Model model) {
        log.warn("Change on inactive version: {}", ex.getMessage());
        model.addAttribute("error", ex.getMessage());
        return "error/409";
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleGeneral(Exception ex, Model model) {
        log.error("Unexpected error", ex);
        model.addAttribute("error", "Ha ocurrido un error inesperado");
        model.addAttribute("details", ex.getMessage());
        return "error/500";
    }
}
