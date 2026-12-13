package es.araujo.checktrans.domain;

import static org.junit.jupiter.api.Assertions.*;

import es.araujo.checktrans.domain.enums.ChecklistStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class ChecklistTest {

    @Test
    void shouldCreateChecklistWithDefaultStatus() {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-001");
        checklist.setInspectorName("Inspector 1");
        checklist.setCheckDate(LocalDateTime.now());

        checklist.onCreate();

        assertEquals(ChecklistStatus.DRAFT, checklist.getStatus());
        assertNotNull(checklist.getCreatedAt());
        assertNotNull(checklist.getUpdatedAt());
    }

    @Test
    void shouldAddAndRemoveItemsInAPhase() {
        ChecklistListPhase phase = new ChecklistListPhase();
        ChecklistItem item = new ChecklistItem();

        phase.addItem(item);
        assertSame(phase, item.getPhase());

        phase.removeItem(item);

        assertTrue(phase.getItems().isEmpty());
        assertNull(item.getPhase());
    }

    @Test
    void shouldExposeThePhasesOfTheLatestVersion() {
        Checklist checklist = new Checklist();
        ChecklistVersion first = version(1);
        ChecklistVersion second = version(2);
        checklist.addVersion(second);
        checklist.addVersion(first);

        assertSame(second.getPhases(), checklist.getPhases());
    }

    private ChecklistVersion version(int number) {
        ChecklistVersion version = new ChecklistVersion();
        version.setVersionNumber(number);
        version.addPhase(new ChecklistListPhase());
        return version;
    }

    @Test
    void shouldUpdateTimestamps() {
        Checklist checklist = new Checklist();
        checklist.onCreate();

        LocalDateTime createdAt = checklist.getCreatedAt();
        LocalDateTime updatedAt = checklist.getUpdatedAt();

        checklist.onUpdate();

        assertEquals(createdAt, checklist.getCreatedAt());
        assertTrue(checklist.getUpdatedAt().isAfter(updatedAt) || checklist.getUpdatedAt().equals(updatedAt));
    }
}
