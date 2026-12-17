package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.AnswerTotalsDTO;
import es.araujo.checktrans.dto.ChecklistOptionDTO;
import es.araujo.checktrans.dto.DashboardAnswerRowDTO;
import es.araujo.checktrans.dto.DashboardCountRowDTO;
import es.araujo.checktrans.dto.DashboardDTO;
import es.araujo.checktrans.dto.DashboardExecutionRowDTO;
import es.araujo.checktrans.dto.DashboardFilterDTO;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.DashboardRepository;
import es.araujo.checktrans.repository.SearchText;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    static final int MAX_ROWS = 10;

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DashboardRepository dashboardRepository;

    private final ChecklistRepository checklistRepository;

    public DashboardService(DashboardRepository dashboardRepository, ChecklistRepository checklistRepository) {
        this.dashboardRepository = dashboardRepository;
        this.checklistRepository = checklistRepository;
    }

    public List<ChecklistOptionDTO> findLists() {
        return checklistRepository.findOptions();
    }

    public DashboardDTO find(DashboardFilterDTO filter) {
        LocalDateTime from = filter.from().atStartOfDay();
        LocalDateTime until = filter.to().plusDays(1).atStartOfDay();
        Long checklistId = filter.checklistId() == null ? 0L : filter.checklistId();
        String inspector = SearchText.pattern(filter.inspector());

        List<DashboardExecutionRowDTO> executions =
                dashboardRepository.findExecutions(from, until, checklistId, inspector);
        List<DashboardAnswerRowDTO> answers = dashboardRepository.findAnswers(from, until, checklistId, inspector);
        AnswerTotalsDTO totals = AnswerTotalsDTO.NONE;
        for (DashboardAnswerRowDTO row : answers) {
            totals = totals.plus(row.answer(), row.total());
        }
        return new DashboardDTO(totals(executions), totals,
                DashboardChart.create(filter.from(), filter.to(), executions),
                failedItems(answers), lists(executions, answers),
                inspectors(dashboardRepository.countPhases(from, until, checklistId, inspector),
                        dashboardRepository.countFailures(from, until, checklistId, inspector)),
                open(checklistId, inspector));
    }

    private static DashboardDTO.Totals totals(List<DashboardExecutionRowDTO> executions) {
        Map<ExecutionStatus, Long> states = executions.stream()
                .collect(Collectors.groupingBy(DashboardExecutionRowDTO::status, Collectors.counting()));
        return new DashboardDTO.Totals(executions.size(),
                states.getOrDefault(ExecutionStatus.IN_PROGRESS, 0L),
                states.getOrDefault(ExecutionStatus.COMPLETED, 0L),
                states.getOrDefault(ExecutionStatus.APPROVED, 0L),
                states.getOrDefault(ExecutionStatus.REJECTED, 0L),
                executions.stream().filter(execution -> execution.failures() > 0).count());
    }

    private List<DashboardDTO.FailedItem> failedItems(List<DashboardAnswerRowDTO> answers) {
        Map<ItemKey, ItemTotals> items = new HashMap<>();
        for (DashboardAnswerRowDTO row : answers) {
            items.merge(new ItemKey(row.checklistId(), row.phase(), row.item()),
                    new ItemTotals(row.listCode(), AnswerTotalsDTO.NONE.plus(row.answer(), row.total()),
                            row.lastItemId()), ItemTotals::join);
        }
        List<Map.Entry<ItemKey, ItemTotals>> worst = items.entrySet().stream()
                .filter(entry -> entry.getValue().totals().no() > 0)
                .sorted(Comparator.comparing((Map.Entry<ItemKey, ItemTotals> entry) -> -entry.getValue().totals().no())
                        .thenComparing(entry -> entry.getValue().totals().answered())
                        .thenComparing(entry -> entry.getValue().listCode())
                        .thenComparing(entry -> entry.getValue().lastItemId()))
                .limit(MAX_ROWS)
                .toList();
        if (worst.isEmpty()) {
            return List.of();
        }
        Map<Long, ChecklistExecutionItem> latest = dashboardRepository
                .findItems(worst.stream().map(entry -> entry.getValue().lastItemId()).toList()).stream()
                .collect(Collectors.toMap(ChecklistExecutionItem::getId, Function.identity()));
        double most = worst.get(0).getValue().totals().no();
        return worst.stream().map(entry -> {
            ItemTotals item = entry.getValue();
            ChecklistExecutionItem last = latest.get(item.lastItemId());
            return new DashboardDTO.FailedItem(item.listCode(), entry.getKey().checklistId(), last.getDescription(),
                    last.getExecutionPhase().getName(), item.totals().no(), item.totals().answered(),
                    100 * item.totals().no() / most);
        }).toList();
    }

    private static List<DashboardDTO.ListRow> lists(List<DashboardExecutionRowDTO> executions,
                                                    List<DashboardAnswerRowDTO> answers) {
        Map<Long, AnswerTotalsDTO> totals = new HashMap<>();
        answers.forEach(row -> totals.merge(row.checklistId(), AnswerTotalsDTO.NONE.plus(row.answer(), row.total()),
                (a, b) -> new AnswerTotalsDTO(a.yes() + b.yes(), a.no() + b.no(), a.na() + b.na())));
        Map<Long, List<DashboardExecutionRowDTO>> byList = executions.stream()
                .collect(Collectors.groupingBy(DashboardExecutionRowDTO::checklistId, LinkedHashMap::new,
                        Collectors.toList()));
        return byList.entrySet().stream()
                .map(entry -> new DashboardDTO.ListRow(entry.getKey(), entry.getValue().get(0).code(),
                        entry.getValue().get(0).name(), entry.getValue().size(),
                        totals.getOrDefault(entry.getKey(), AnswerTotalsDTO.NONE)))
                .sorted(Comparator.comparing((DashboardDTO.ListRow row) -> -row.executions())
                        .thenComparing(DashboardDTO.ListRow::code))
                .toList();
    }

    private static List<DashboardDTO.InspectorRow> inspectors(List<DashboardCountRowDTO> phases,
                                                              List<DashboardCountRowDTO> failures) {
        Map<String, DashboardDTO.InspectorRow> rows = new HashMap<>();
        phases.stream()
                .sorted(Comparator.comparing((DashboardCountRowDTO row) -> -row.total())
                        .thenComparing(DashboardCountRowDTO::name, Comparator.reverseOrder()))
                .forEach(row -> add(rows, row.name(), row.total(), 0));
        failures.stream()
                .sorted(Comparator.comparing(DashboardCountRowDTO::name, Comparator.reverseOrder()))
                .forEach(row -> add(rows, row.name(), 0, row.total()));
        rows.remove("");
        return rows.values().stream()
                .sorted(Comparator.comparing((DashboardDTO.InspectorRow row) -> -row.phases())
                        .thenComparing(DashboardDTO.InspectorRow::name))
                .toList();
    }

    private static void add(Map<String, DashboardDTO.InspectorRow> rows, String name, long phases, long failures) {
        rows.merge(SearchText.pattern(name), new DashboardDTO.InspectorRow(name.trim(), phases, failures),
                (a, b) -> new DashboardDTO.InspectorRow(a.name(), a.phases() + b.phases(),
                        a.failures() + b.failures()));
    }

    private List<DashboardDTO.OpenRow> open(Long checklistId, String inspector) {
        LocalDate today = LocalDate.now();
        return dashboardRepository.findOpen(checklistId, inspector, PageRequest.of(0, MAX_ROWS)).stream()
                .map(execution -> new DashboardDTO.OpenRow(execution.id(), execution.code(), execution.name(),
                        execution.start().format(DATE_TIME),
                        Math.max(0, ChronoUnit.DAYS.between(execution.start().toLocalDate(), today))))
                .toList();
    }

    private record ItemKey(Long checklistId, String phase, String item) {
    }

    private record ItemTotals(String listCode, AnswerTotalsDTO totals, Long lastItemId) {

        private ItemTotals join(ItemTotals other) {
            return new ItemTotals(listCode, new AnswerTotalsDTO(totals.yes() + other.totals.yes(),
                    totals.no() + other.totals.no(), totals.na() + other.totals.na()),
                    Math.max(lastItemId, other.lastItemId));
        }
    }
}
