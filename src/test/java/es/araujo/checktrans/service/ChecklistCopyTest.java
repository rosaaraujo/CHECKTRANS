package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.domain.template.ChecklistItem;
import es.araujo.checktrans.domain.template.ChecklistPhase;
import es.araujo.checktrans.domain.template.ChecklistTemplate;
import es.araujo.checktrans.domain.template.ChecklistTemplateVersion;
import es.araujo.checktrans.dto.ChecklistCreateDTO;
import es.araujo.checktrans.dto.ChecklistDTO;
import es.araujo.checktrans.dto.ChecklistItemDTO;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import(ChecklistService.class)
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
    void shouldPutAdditionalItemsInTheirOwnPhase() {
        ChecklistItemDTO additional = new ChecklistItemDTO();
        additional.setDescription("Extra");
        ChecklistCreateDTO createDTO = createDTO(template("Elemento"));
        createDTO.setName("Mi lista");
        createDTO.setItems(List.of(additional));

        ChecklistDTO created = checklistService.create(createDTO);

        assertEquals("Mi lista", created.getName());
        assertEquals("Elementos adicionales", created.getPhases().get(1).getPhaseName());
        assertEquals(2, created.getPhases().get(1).getPhaseOrder());
    }

    private ChecklistCreateDTO createDTO(ChecklistTemplate template) {
        ChecklistCreateDTO createDTO = new ChecklistCreateDTO();
        createDTO.setCode("CT-001");
        createDTO.setInspectorName("Inspector");
        createDTO.setCheckDate(LocalDateTime.now());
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
