package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.ApiPageDTO;
import es.araujo.checktrans.dto.ChecklistViewDTO;
import es.araujo.checktrans.service.ChecklistService;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/checklists")
public class ChecklistApiController {

    private final ChecklistService checklistService;

    public ChecklistApiController(ChecklistService checklistService) {
        this.checklistService = checklistService;
    }

    @GetMapping
    public ApiPageDTO<ChecklistViewDTO> list(@RequestParam(required = false) String text,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return ApiPageDTO.from(checklistService.searchIgnoringAccents(text,
                ApiPageDTO.request(page, size, Sort.by("code"))), ChecklistViewDTO::summary);
    }

    @GetMapping("/{id}")
    public ChecklistViewDTO view(@PathVariable Long id) {
        return checklistService.findView(id);
    }
}
