package es.araujo.checktrans.repository;

import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.dto.ChecklistOptionDTO;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistRepository extends JpaRepository<Checklist, Long> {

    boolean existsByCode(String code);

    @Query("select new es.araujo.checktrans.dto.ChecklistOptionDTO(c.id, c.code, c.name) from Checklist c order by c.code")
    List<ChecklistOptionDTO> findOptions();

    @Query("select c from Checklist c where :text = ''"
            + " or " + SearchText.FOLD + "c.code" + SearchText.LIKE + ":text" + SearchText.ESCAPE
            + " or " + SearchText.FOLD + "c.name" + SearchText.LIKE + ":text" + SearchText.ESCAPE)
    Page<Checklist> searchByPattern(String text, Pageable pageable);

    Page<Checklist> findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase(String code, String name, Pageable pageable);
}
