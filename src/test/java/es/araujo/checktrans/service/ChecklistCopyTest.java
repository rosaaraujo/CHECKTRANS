package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;

import es.araujo.checktrans.audit.AuthorNames;
import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementDefinition;
import es.araujo.checktrans.dto.CharacteristicDTO;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.domain.template.ChecklistItem;
import es.araujo.checktrans.domain.template.ChecklistPhase;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import java.util.List;
import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistExecution;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistVersionDTO;
import es.araujo.checktrans.exception.ConcurrentChecklistChangeException;
import es.araujo.checktrans.exception.TemplateContentException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import({ChecklistService.class, AuthorNames.class})
class ChecklistCopyTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ChecklistService checklistService;

    @Test
    void shouldCopyDescriptionOf500Characters_whenCreatingFromTemplate() {
        ChecklistTemplate template = template("x".repeat(500));
        ChecklistCreateDTO createDTO = createDTO(template);

        ChecklistDTO created = checklistService.create(createDTO);
        entityManager.flush();

        assertEquals(500, created.getPhases().get(0).getItems().get(0).getDescription().length());
    }

    @Test
    void shouldCopyEveryPhaseAndItemOptions_whenCreatingFromTemplate() {
        ChecklistTemplate template = template("Estado");
        ChecklistTemplateVersion templateVersion = template.getVersions().get(0);
        ChecklistItem templateItem = templateVersion.getPhases().get(0).getItems().get(0);
        templateItem.setItemType(ItemType.SELECT);
        templateItem.setOptions("Bueno-Malo");
        ChecklistPhase emptyPhase = new ChecklistPhase();
        emptyPhase.setCode("F2");
        emptyPhase.setName("Vacia");
        emptyPhase.setPhaseOrder(2);
        templateVersion.addPhase(emptyPhase);
        entityManager.flush();

        ChecklistDTO created = checklistService.create(createDTO(template));
        entityManager.flush();
        entityManager.clear();
        ChecklistDTO found = checklistService.findById(created.getId());

        assertEquals("Plantilla", found.getName());
        assertEquals(1, found.getVersionNumber());
        assertEquals(1, found.getTemplateVersionNumber());
        assertEquals(2, found.getPhaseCount());
        assertEquals("Vacia", found.getPhases().get(1).getPhaseName());
        assertEquals("Bueno-Malo", found.getPhases().get(0).getItems().get(0).getOptions());
    }

    @Test
    void shouldNotChangeTheList_whenTheTemplateChangesLater() {
        ChecklistTemplate template = template("Original");
        ChecklistDTO created = checklistService.create(createDTO(template));
        entityManager.flush();

        template.getVersions().get(0).getPhases().get(0).getItems().get(0).setDescription("Cambiado");
        entityManager.flush();
        entityManager.clear();

        ChecklistDTO found = checklistService.findById(created.getId());
        assertEquals("Original", found.getPhases().get(0).getItems().get(0).getDescription());
    }

    @Test
    void shouldCreateANewVersion_withoutChangingTheTemplateOrStartedExecutions() {
        ChecklistTemplate template = template("Original");
        Long id = checklistService.create(createDTO(template)).getId();
        flushAndClear();
        ChecklistExecution execution = new ChecklistExecution();
        execution.setChecklist(entityManager.find(Checklist.class, id));
        execution.setVersion(execution.getChecklist().getCurrentVersion().orElseThrow());
        execution.setStartDateTime(LocalDateTime.now());
        execution.setStatus(ExecutionStatus.IN_PROGRESS);
        entityManager.persist(execution);
        ChecklistEditDTO edit = checklistService.findContent(id);
        edit.getPhases().get(0).getItems().get(0).setDescription("Cambiado");

        boolean saved = checklistService.update(id, edit);
        flushAndClear();

        assertTrue(saved);
        assertEquals(2, checklistService.findById(id).getVersionNumber());
        assertEquals("Cambiado", checklistService.findContent(id).getPhases().get(0).getItems().get(0).getDescription());
        assertEquals("Original", checklistService.findVersionContent(id, 1)
                .getPhases().get(0).getItems().get(0).getDescription());
        assertEquals(List.of(2, 1), checklistService.findVersions(id).stream()
                .map(ChecklistVersionDTO::getVersionNumber).toList());
        assertEquals("Original", entityManager.find(ChecklistTemplate.class, template.getId())
                .getVersions().get(0).getPhases().get(0).getItems().get(0).getDescription());
    }

    @Test
    void shouldNotCreateAVersion_whenNothingChanges() {
        Long id = checklistService.create(createDTO(template("Original"))).getId();
        flushAndClear();

        boolean saved = checklistService.update(id, checklistService.findContent(id));

        assertFalse(saved);
        assertEquals(1, checklistService.findById(id).getVersionNumber());
    }

    @Test
    void shouldRejectTheSecondOfTwoSimultaneousEdits() {
        Long id = checklistService.create(createDTO(template("Original"))).getId();
        flushAndClear();
        ChecklistEditDTO first = checklistService.findContent(id);
        ChecklistEditDTO second = checklistService.findContent(id);
        first.setName("Primera");
        second.setName("Segunda");
        checklistService.update(id, first);
        flushAndClear();

        assertThrows(ConcurrentChecklistChangeException.class, () -> checklistService.update(id, second));
    }

    @Test
    void shouldRejectRepeatedItemCodes() {
        Long id = checklistService.create(createDTO(template("Original"))).getId();
        flushAndClear();
        ChecklistEditDTO edit = checklistService.findContent(id);
        edit.getPhases().get(0).getItems().add(edit.getPhases().get(0).getItems().get(0));

        TemplateContentException error = assertThrows(TemplateContentException.class,
                () -> checklistService.update(id, edit));

        assertTrue(error.getErrors().containsKey("phases[0].items[1].code"));
    }

    @Test
    void shouldCreateTheFirstVersionOfABlankList_whenItIsSaved() {
        ChecklistCreateDTO blank = new ChecklistCreateDTO();
        blank.setCode("CT-002");
        blank.setName("En blanco");
        Long id = checklistService.create(blank).getId();
        flushAndClear();
        ChecklistEditDTO edit = checklistService.findContent(id);
        ChecklistPhaseCreateDTO phase = new ChecklistPhaseCreateDTO();
        phase.setCode("F1");
        phase.setName("Fase");
        edit.getPhases().add(phase);
        assertNull(edit.getBaseVersionId());

        checklistService.update(id, edit);
        flushAndClear();

        assertEquals(1, checklistService.findById(id).getVersionNumber());
        assertEquals(1, checklistService.findById(id).getPhaseCount());
    }

    @Test
    void shouldCopyAndEditTheElementsOfAPhase() {
        ChecklistTemplate template = template("Original");
        template.getVersions().get(0).getPhases().get(0).setElements(List.of(new ElementDefinition("Extintor",
                List.of(new CharacteristicDefinition("Estado", "SELECT", "Bueno-Malo", true)))));
        entityManager.flush();
        Long id = checklistService.create(createDTO(template)).getId();
        flushAndClear();
        assertFalse(checklistService.update(id, checklistService.findContent(id)));
        ChecklistEditDTO edit = checklistService.findContent(id);
        CharacteristicDTO state = edit.getPhases().get(0).getElements().get(0).getCharacteristics().get(0);
        state.setOptions("Bueno");

        TemplateContentException error = assertThrows(TemplateContentException.class,
                () -> checklistService.update(id, edit));
        state.setOptions("Bueno - Regular");
        checklistService.update(id, edit);
        flushAndClear();

        assertTrue(error.getErrors().containsKey("phases[0].elements[0].characteristics[0].options"));
        assertEquals("Bueno-Regular", checklistService.findById(id).getPhases().get(0).getElements().get(0)
                .characteristics().get(0).options());
        assertEquals("Bueno-Malo", checklistService.findVersionContent(id, 1).getPhases().get(0).getElements()
                .get(0).getCharacteristics().get(0).getOptions());
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private ChecklistCreateDTO createDTO(ChecklistTemplate template) {
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");
        createDTO.setTemplateId(template.getId());
        return createDTO;
    }

    private ChecklistTemplate template(String description) {
        ChecklistTemplate template = new ChecklistTemplate();
        template.setCode("TMP-001");
        template.setName("Plantilla");
        ChecklistTemplateVersion version = new ChecklistTemplateVersion();
        version.setVersionNumber(1);
        version.setActiveVersion(true);
        template.addVersion(version);
        ChecklistPhase phase = new ChecklistPhase();
        phase.setCode("F1");
        phase.setName("Fase");
        phase.setPhaseOrder(1);
        version.addPhase(phase);
        ChecklistItem item = new ChecklistItem();
        item.setCode("I1");
        item.setItemOrder(1);
        item.setDescription(description);
        item.setItemType(ItemType.YES_NO_NA);
        item.setRequired(true);
        phase.addItem(item);
        return entityManager.persistFlushFind(template);
    }
}
