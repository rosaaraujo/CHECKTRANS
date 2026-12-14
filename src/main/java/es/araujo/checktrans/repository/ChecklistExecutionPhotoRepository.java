package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.ChecklistExecutionPhoto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChecklistExecutionPhotoRepository extends JpaRepository<ChecklistExecutionPhoto, Long> {

    void deleteByExecutionItemId(Long executionItemId);
}
