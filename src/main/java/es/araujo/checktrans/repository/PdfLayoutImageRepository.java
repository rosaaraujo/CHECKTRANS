package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.PdfLayoutImage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PdfLayoutImageRepository extends JpaRepository<PdfLayoutImage, Long> {

    Optional<PdfLayoutImage> findByIdAndChecklistId(Long id, Long checklistId);

    List<PdfLayoutImage> findByChecklistIdAndIdIn(Long checklistId, Collection<Long> ids);

    long countByChecklistId(Long checklistId);

    @Modifying(flushAutomatically = true)
    @Query("delete from PdfLayoutImage i where i.checklistId = :checklistId and i.id not in :used")
    void deleteUnused(Long checklistId, Collection<Long> used);
}
