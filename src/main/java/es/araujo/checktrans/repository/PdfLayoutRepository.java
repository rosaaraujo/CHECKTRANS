package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.PdfLayout;
import es.araujo.checktrans.dto.PdfLayoutSourceDTO;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PdfLayoutRepository extends JpaRepository<PdfLayout, Long> {

    Optional<PdfLayout> findByChecklistId(Long checklistId);

    @Query("select new es.araujo.checktrans.dto.PdfLayoutSourceDTO(c.id, c.code, c.name) "
            + "from PdfLayout l join l.checklist c where c.id <> :checklistId order by c.code")
    List<PdfLayoutSourceDTO> findSources(Long checklistId);

    @Query("select l.checklist.id from PdfLayout l where l.checklist.id in :checklistIds")
    List<Long> findDesigned(Collection<Long> checklistIds);
}
