package es.araujo.checktrans.repository;

import static org.junit.jupiter.api.Assertions.*;

import es.araujo.checktrans.domain.Checklist;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class ChecklistRepositoryTest {

    @Autowired
    private ChecklistRepository checklistRepository;

    @Test
    void shouldSaveAndFindChecklist() {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-001");
        checklist.setName("Lista");
        checklist.onCreate();

        Checklist saved = checklistRepository.save(checklist);

        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
    }

    @Test
    void shouldCheckCodeExistence() {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-UNIQUE");
        checklist.setName("Lista");
        checklist.onCreate();
        checklistRepository.save(checklist);

        assertTrue(checklistRepository.existsByCode("CT-UNIQUE"));
        assertFalse(checklistRepository.existsByCode("NONEXISTENT"));
    }

    @Test
    void shouldFindByCodeOrName() {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-002");
        checklist.setName("Camion frigorifico");
        checklist.onCreate();
        checklistRepository.save(checklist);
        PageRequest page = PageRequest.of(0, 10);

        assertEquals(1, checklistRepository
                .findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase("ct-002", "ct-002", page)
                .getTotalElements());
        assertEquals(1, checklistRepository
                .findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase("frigo", "frigo", page)
                .getTotalElements());
        assertEquals(0, checklistRepository
                .findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase("grua", "grua", page)
                .getTotalElements());
    }
}
