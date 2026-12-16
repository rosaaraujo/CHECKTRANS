package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.PdfLayout;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PdfLayoutRepository extends JpaRepository<PdfLayout, Long> {

    Optional<PdfLayout> findByChecklistId(Long checklistId);
}
