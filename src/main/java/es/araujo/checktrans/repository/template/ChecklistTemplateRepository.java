package es.araujo.checktrans.repository.template;

import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.repository.SearchText;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ChecklistTemplateRepository extends JpaRepository<ChecklistTemplate, Long> {

    Optional<ChecklistTemplate> findByCode(String code);

    List<ChecklistTemplate> findByActiveTrue();

    boolean existsByCode(String code);

    @Query("select t from ChecklistTemplate t where t.active in :states and (:text = ''"
            + " or " + SearchText.FOLD + "t.code" + SearchText.LIKE + ":text" + SearchText.ESCAPE
            + " or " + SearchText.FOLD + "t.name" + SearchText.LIKE + ":text" + SearchText.ESCAPE + ")")
    Page<ChecklistTemplate> search(String text, Collection<Boolean> states, Pageable pageable);

    Page<ChecklistTemplate> findByNameContainingIgnoreCase(String name, Pageable pageable);
}
