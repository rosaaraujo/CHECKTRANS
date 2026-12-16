package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.ApiPageDTO;
import es.araujo.checktrans.dto.TemplateViewDTO;
import es.araujo.checktrans.exception.InvalidParameterException;
import es.araujo.checktrans.service.ChecklistTemplateService;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/templates")
public class TemplateApiController {

    private final ChecklistTemplateService templateService;

    public TemplateApiController(ChecklistTemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public ApiPageDTO<TemplateViewDTO> list(@RequestParam(required = false) String text,
                                            @RequestParam(defaultValue = "true") String active,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "20") int size) {
        return ApiPageDTO.from(templateService.search(text, states(active),
                ApiPageDTO.request(page, size, Sort.by("code"))), TemplateViewDTO::summary);
    }

    @GetMapping("/{id}")
    public TemplateViewDTO view(@PathVariable Long id) {
        return templateService.findView(id);
    }

    private static Set<Boolean> states(String active) {
        return switch (active) {
            case "true" -> Set.of(true);
            case "false" -> Set.of(false);
            case "all" -> Set.of(true, false);
            default -> throw new InvalidParameterException("active");
        };
    }
}
