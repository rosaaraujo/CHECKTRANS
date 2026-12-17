package es.araujo.checktrans.controller;

import es.araujo.checktrans.dto.DashboardFilterDTO;
import es.araujo.checktrans.service.DashboardService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/dashboard")
    public String show(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       @RequestParam(required = false) Long checklistId,
                       @RequestParam(required = false) String inspector,
                       Model model) {
        DashboardFilterDTO filter = DashboardFilterDTO.of(from, to, checklistId, inspector);
        model.addAttribute("filter", filter);
        model.addAttribute("lists", dashboardService.findLists());
        model.addAttribute("today", LocalDate.now());
        if (!filter.isDateRangeInverted()) {
            model.addAttribute("data", dashboardService.find(filter));
        }
        return "dashboard/index";
    }
}
