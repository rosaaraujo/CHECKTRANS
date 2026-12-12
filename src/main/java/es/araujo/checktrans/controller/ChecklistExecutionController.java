package es.araujo.checktrans.controller;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.RequiredItemsPendingException;
import es.araujo.checktrans.service.ChecklistExecutionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/executions")
public class ChecklistExecutionController {

    private static final Logger log = LoggerFactory.getLogger(ChecklistExecutionController.class);

    private final ChecklistExecutionService executionService;

    public ChecklistExecutionController(ChecklistExecutionService executionService) {
        this.executionService = executionService;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        Page<ChecklistExecutionDTO> executions = executionService.findAll(
                PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "createdAt")));
        model.addAttribute("executions", executions);
        return "execution/list";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ChecklistExecutionDTO execution = executionService.findById(id);
        model.addAttribute("execution", execution);
        if (execution.getStatus() == ExecutionStatus.IN_PROGRESS) {
            return "execution/execute";
        }
        return "execution/detail";
    }

    @PostMapping("/start/{checklistId}")
    public String start(@PathVariable Long checklistId, RedirectAttributes redirectAttributes) {
        ChecklistExecutionDTO execution = executionService.startExecution(checklistId);
        redirectAttributes.addFlashAttribute("success", "Ejecuci\u00f3n en curso abierta correctamente");
        return "redirect:/executions/" + execution.getId();
    }

    @PostMapping("/{id}/save")
    public String save(@PathVariable Long id,
                       @ModelAttribute ExecutionSaveDTO saveDTO,
                       RedirectAttributes redirectAttributes) {
        try {
            executionService.saveItems(id, saveDTO);
            redirectAttributes.addFlashAttribute("success", "Progreso guardado correctamente");
        } catch (ExecutionClosedException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/executions/" + id;
    }

    @PostMapping("/{id}/complete")
    public String complete(@PathVariable Long id,
                           @ModelAttribute ExecutionSaveDTO saveDTO,
                           RedirectAttributes redirectAttributes) {
        try {
            executionService.saveItems(id, saveDTO);
            executionService.complete(id);
            redirectAttributes.addFlashAttribute("success", "Ejecuci\u00f3n completada correctamente");
        } catch (ExecutionClosedException | RequiredItemsPendingException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/executions/" + id;
    }
}
