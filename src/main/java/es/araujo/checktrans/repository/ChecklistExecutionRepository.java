package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistExecutionRepository extends JpaRepository<ChecklistExecution, Long> {

    String TEXT_MATCH = SearchText.LIKE + ":text" + SearchText.ESCAPE;

    String INSPECTOR_MATCH = SearchText.LIKE + ":inspector" + SearchText.ESCAPE;

    @Query("select e from ChecklistExecution e join e.checklist c"
            + " where e.status in :statuses and (:checklistId = 0L or c.id = :checklistId)"
            + " and e.startDateTime >= :from and e.startDateTime < :until"
            + " and (:inspector = '' or exists (select p.id from ChecklistExecutionPhase p"
            + " where p.execution = e and " + SearchText.FOLD + "p.inspectorName" + INSPECTOR_MATCH + "))"
            + " and (:text = ''"
            + " or " + SearchText.FOLD + "c.code" + TEXT_MATCH
            + " or " + SearchText.FOLD + "c.name" + TEXT_MATCH
            + " or exists (select p.id from ChecklistExecutionPhase p"
            + " where p.execution = e and " + SearchText.FOLD + "p.observations" + TEXT_MATCH + ")"
            + " or exists (select h.id from ChecklistExecutionHeader h"
            + " where h.inspection.execution = e and " + SearchText.FOLD + "h.value" + TEXT_MATCH + ")"
            + " or exists (select i.id from ChecklistExecutionItem i"
            + " where i.executionPhase.execution = e and (" + SearchText.FOLD + "i.observations" + TEXT_MATCH
            + " or (i.itemType in ('TEXT', 'NUMBER', 'SELECT') and "
            + SearchText.FOLD + "i.value" + TEXT_MATCH + "))))")
    Page<ChecklistExecution> search(@Param("text") String text,
                                    @Param("inspector") String inspector,
                                    @Param("statuses") Collection<ExecutionStatus> statuses,
                                    @Param("from") LocalDateTime from,
                                    @Param("until") LocalDateTime until,
                                    @Param("checklistId") Long checklistId,
                                    Pageable pageable);

    List<ChecklistExecution> findByChecklistIdOrderByCreatedAtDescIdDesc(Long checklistId);

    Optional<ChecklistExecution> findTopByVersionIdAndStatusNotOrderByCreatedAtDescIdDesc(Long versionId,
                                                                                           ExecutionStatus status);

    Optional<ChecklistExecution> findTopByChecklistIdOrderByCreatedAtDescIdDesc(Long checklistId);

    @Query("select e.id from ChecklistExecution e where e.id in :ids")
    List<Long> findExistingIds(@Param("ids") Collection<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ChecklistExecution e where e.id = :id")
    Optional<ChecklistExecution> findForUpdate(@Param("id") Long id);

    boolean existsByChecklistId(Long checklistId);

    Optional<ChecklistExecution> findFirstByChecklistIdAndStatusOrderByCreatedAtDescIdDesc(Long checklistId, ExecutionStatus status);
}
