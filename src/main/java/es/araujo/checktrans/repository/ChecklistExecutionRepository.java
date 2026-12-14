package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistExecutionRepository extends JpaRepository<ChecklistExecution, Long> {

    @Query("""
            select e from ChecklistExecution e
            where e.status in :statuses
              and (:inspector = '' or exists (
                  select p.id from ChecklistExecutionPhase p
                  where p.execution = e
                    and lower(p.inspectorName) like lower(concat('%', :inspector, '%'))))
            """)
    Page<ChecklistExecution> search(@Param("inspector") String inspector,
                                    @Param("statuses") Collection<ExecutionStatus> statuses,
                                    Pageable pageable);

    List<ChecklistExecution> findByChecklistIdOrderByCreatedAtDescIdDesc(Long checklistId);

    Optional<ChecklistExecution> findTopByChecklistIdOrderByCreatedAtDescIdDesc(Long checklistId);

    boolean existsByChecklistId(Long checklistId);

    Optional<ChecklistExecution> findFirstByChecklistIdAndStatusOrderByCreatedAtDescIdDesc(Long checklistId, ExecutionStatus status);
}
