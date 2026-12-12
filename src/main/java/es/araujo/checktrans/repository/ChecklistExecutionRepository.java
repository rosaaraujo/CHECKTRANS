package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistExecutionRepository extends JpaRepository<ChecklistExecution, Long> {

    Page<ChecklistExecution> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Optional<ChecklistExecution> findTopByChecklistIdOrderByCreatedAtDesc(Long checklistId);

    boolean existsByChecklistId(Long checklistId);

    Optional<ChecklistExecution> findFirstByChecklistIdAndStatusOrderByCreatedAtDesc(Long checklistId, ExecutionStatus status);
}
