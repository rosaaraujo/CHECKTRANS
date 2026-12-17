package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.ChecklistExecutionItem;
import es.araujo.checktrans.dto.DashboardAnswerRowDTO;
import es.araujo.checktrans.dto.DashboardCountRowDTO;
import es.araujo.checktrans.dto.DashboardExecutionRowDTO;
import es.araujo.checktrans.dto.DashboardOpenDTO;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

public interface DashboardRepository extends Repository<ChecklistExecution, Long> {

    String INSPECTOR = "(:inspector = '' or " + SearchText.FOLD + "p.inspectorName" + SearchText.LIKE
            + ":inspector" + SearchText.ESCAPE + ")";

    String LIST = "(:checklistId = 0L or e.checklist.id = :checklistId)";

    String PARTICIPATED = "(:inspector = '' or exists (select p.id from ChecklistExecutionPhase p"
            + " where p.execution = e and " + INSPECTOR + "))";

    String PERIOD = " where e.startDateTime >= :from and e.startDateTime < :until and " + LIST;

    String YES_NO = "(i.itemType is null or i.itemType = 'YES_NO_NA')";

    @Query("select new es.araujo.checktrans.dto.DashboardExecutionRowDTO(e.id, c.id, c.code, c.name,"
            + " e.startDateTime, e.status,"
            + " (select count(i.id) from ChecklistExecutionItem i join i.executionPhase p"
            + " where p.execution = e and i.value = 'NO' and " + YES_NO + " and " + INSPECTOR + "))"
            + " from ChecklistExecution e join e.checklist c" + PERIOD + " and " + PARTICIPATED
            + " order by e.startDateTime")
    List<DashboardExecutionRowDTO> findExecutions(LocalDateTime from, LocalDateTime until, Long checklistId,
                                                  String inspector);

    @Query("select new es.araujo.checktrans.dto.DashboardAnswerRowDTO(c.id, c.code, coalesce(l.code, p.code),"
            + " i.code, i.value, count(i.id), max(i.id))"
            + " from ChecklistExecutionItem i join i.executionPhase p join p.execution e join e.checklist c"
            + " left join ChecklistListPhase l on l.version = e.version and l.phaseOrder = p.phaseOrder"
            + PERIOD + " and i.value in ('SI', 'NO', 'NA') and " + YES_NO + " and " + INSPECTOR
            + " group by c.id, c.code, coalesce(l.code, p.code), i.code, i.value")
    List<DashboardAnswerRowDTO> findAnswers(LocalDateTime from, LocalDateTime until, Long checklistId,
                                            String inspector);

    @Query("select i from ChecklistExecutionItem i join fetch i.executionPhase where i.id in :ids")
    List<ChecklistExecutionItem> findItems(Collection<Long> ids);

    @Query("select new es.araujo.checktrans.dto.DashboardCountRowDTO(p.inspectorName, count(p.id))"
            + " from ChecklistExecutionPhase p join p.execution e" + PERIOD
            + " and p.completedAt is not null and p.phaseOrder > 0 and p.inspectorName is not null and " + INSPECTOR
            + " group by p.inspectorName")
    List<DashboardCountRowDTO> countPhases(LocalDateTime from, LocalDateTime until, Long checklistId,
                                           String inspector);

    @Query("select new es.araujo.checktrans.dto.DashboardCountRowDTO(p.inspectorName, count(i.id))"
            + " from ChecklistExecutionItem i join i.executionPhase p join p.execution e" + PERIOD
            + " and i.value = 'NO' and " + YES_NO + " and p.inspectorName is not null and " + INSPECTOR
            + " group by p.inspectorName")
    List<DashboardCountRowDTO> countFailures(LocalDateTime from, LocalDateTime until, Long checklistId,
                                             String inspector);

    @Query("select new es.araujo.checktrans.dto.DashboardOpenDTO(e.id, c.code, c.name, e.startDateTime)"
            + " from ChecklistExecution e join e.checklist c"
            + " where e.status = es.araujo.checktrans.domain.enums.ExecutionStatus.IN_PROGRESS and " + LIST
            + " and " + PARTICIPATED + " order by e.startDateTime, e.id")
    List<DashboardOpenDTO> findOpen(Long checklistId, String inspector, Pageable pageable);
}
