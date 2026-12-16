package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.PdfLayout;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PdfLayoutRepository extends JpaRepository<PdfLayout, Long> {

    Optional<PdfLayout> findByChecklistId(Long checklistId);

    @Query("select l.checklist.id from PdfLayout l where l.checklist.id in :checklistIds")
    List<Long> findDesigned(Collection<Long> checklistIds);
}
