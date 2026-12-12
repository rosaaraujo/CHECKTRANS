package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecutionPhase;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistExecutionPhaseRepository extends JpaRepository<ChecklistExecutionPhase, Long> {

    List<ChecklistExecutionPhase> findByExecutionIdOrderByPhaseOrderAsc(Long executionId);
}
