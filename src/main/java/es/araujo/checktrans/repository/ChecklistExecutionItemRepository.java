package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecutionItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistExecutionItemRepository extends JpaRepository<ChecklistExecutionItem, Long> {

    List<ChecklistExecutionItem> findByExecutionPhaseIdOrderByItemOrderAsc(Long executionPhaseId);
}
