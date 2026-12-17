package es.araujo.checktrans.service;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.araujo.checktrans.audit.AuthorNames;
import es.araujo.checktrans.audit.CurrentAuthor;
import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementDefinition;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.ChecklistHeaderValue;
import es.araujo.checktrans.domain.ChecklistItem;
import es.araujo.checktrans.domain.ChecklistListPhase;
import es.araujo.checktrans.domain.ChecklistVersion;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.domain.enums.ItemType;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.ExecutionFilterDTO;
import es.araujo.checktrans.dto.ExecutionSaveDTO;
import es.araujo.checktrans.exception.ExecutionClosedException;
import es.araujo.checktrans.exception.InspectionRejectedException;
import es.araujo.checktrans.exception.InvalidStatusTransitionException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@Import({ChecklistExecutionService.class, AuthorNames.class, CurrentAuthor.class})
class ChecklistExecutionServiceTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ChecklistExecutionService executionService;

    @Test
    void shouldCreateOneInspectionForHeadersAndOnePerPhase() {
        Checklist checklist = checklist(true);

        ChecklistExecutionDTO execution = executionService.startExecution(checklist.getId());

        assertEquals(List.of("I-00", "I-01", "I-02"),
                execution.getPhases().stream().map(ChecklistExecutionPhaseDTO::getCode).toList());
        assertEquals("Matricula", execution.getPhases().get(0).getHeaders().get(0).getHeaderLabel());
        assertEquals("Bueno-Malo", execution.getPhases().get(1).getItems().get(0).getOptions());
        assertEquals(execution.getPhases().get(0).getId(), execution.getCurrentInspectionId());
    }

    @Test
    void shouldSkipTheHeaderInspection_whenThereAreNoHeaders() {
        Checklist checklist = checklist(false);

        ChecklistExecutionDTO execution = executionService.startExecution(checklist.getId());

        assertEquals("I-01", execution.getPhases().get(0).getCode());
        assertEquals(2, execution.getPhases().size());
    }

    @Test
    void shouldReopenTheExecutionInProgress_insteadOfCreatingAnother() {
        Checklist checklist = checklist(true);
        Long first = executionService.startExecution(checklist.getId()).getId();

        Long second = executionService.startExecution(checklist.getId()).getId();

        assertEquals(first, second);
    }

    @Test
    void shouldStartFromTheBeginningKeepingTheExecutionInProgress() {
        Checklist checklist = checklist(true);
        Long first = executionService.startExecution(checklist.getId()).getId();

        ChecklistExecutionDTO second = executionService.startNewExecution(checklist.getId());

        assertNotEquals(first, second.getId());
        assertEquals(0, second.getCompletedCount());
        assertEquals(ExecutionStatus.IN_PROGRESS, executionService.findById(first).getStatus());
        assertEquals(second.getId(),
                executionService.findInProgressByChecklist(List.of(checklist.getId())).get(checklist.getId()).getId());
    }

    @Test
    void shouldKeepItsVersion_whenTheListGetsANewOne() {
        Checklist checklist = checklist(false);
        Long id = executionService.startExecution(checklist.getId()).getId();
        ChecklistVersion second = new ChecklistVersion();
        second.setVersionNumber(2);
        checklist.addVersion(second);
        entityManager.flush();
        entityManager.clear();

        ChecklistExecutionDTO execution = executionService.findById(id);

        assertEquals(1, execution.getVersionNumber());
        assertEquals(2, execution.getPhases().size());
    }

    @Test
    void shouldNotStart_whenTheListHasNoContent() {
        Checklist checklist = new Checklist();
        checklist.setCode("VACIA");
        checklist.setName("Vacia");
        entityManager.persistAndFlush(checklist);

        assertThrows(InspectionRejectedException.class, () -> executionService.startExecution(checklist.getId()));
        assertThrows(ResourceNotFoundException.class, () -> executionService.startExecution(999L));
    }

    @Test
    void shouldNotAllowSkippingInspections() {
        ChecklistExecutionDTO execution = executionService.startExecution(checklist(true).getId());
        Long later = execution.getPhases().get(1).getId();

        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveInspection(execution.getId(), later, form()));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.completeInspection(execution.getId(), later));
    }

    @Test
    void shouldRequireInspectorDateAndMandatoryFields() {
        ChecklistExecutionDTO execution = executionService.startExecution(checklist(true).getId());

        InspectionRejectedException exception = assertThrows(InspectionRejectedException.class,
                () -> executionService.completeInspection(execution.getId(), execution.getCurrentInspectionId()));

        assertEquals("No se puede completar la inspecci\u00f3n. Falta: Inspector, Fecha, Matricula",
                exception.getMessage());
    }

    @Test
    void shouldRejectAnswersOutsideTheOptions() {
        ChecklistExecutionDTO execution = executionService.startExecution(checklist(false).getId());
        ChecklistExecutionPhaseDTO first = execution.getPhases().get(0);
        ExecutionSaveDTO form = form();
        form.setItems(answers(first, "SI"));

        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveInspection(execution.getId(), first.getId(), form));
    }

    @Test
    void shouldCompleteTheExecution_whenTheLastInspectionIsCompleted() {
        ChecklistExecutionDTO execution = completeAll();

        assertEquals(ExecutionStatus.COMPLETED, execution.getStatus());
        assertNotNull(execution.getEndDateTime());
        assertNull(execution.getCurrentInspectionId());
        assertEquals("Ana", execution.getPhases().get(2).getInspectorName());
        assertEquals("NA", execution.getPhases().get(2).getItems().get(0).getValue());
        assertThrows(ExecutionClosedException.class, () -> executionService.saveInspection(
                execution.getId(), execution.getPhases().get(2).getId(), form()));
    }

    @Test
    void shouldReopenOnlyTheLastCompletedInspection() {
        ChecklistExecutionDTO execution = completeAll();

        ChecklistExecutionDTO reopened = executionService.reopen(execution.getId());

        assertEquals(ExecutionStatus.IN_PROGRESS, reopened.getStatus());
        assertEquals(execution.getPhases().get(2).getId(), reopened.getCurrentInspectionId());
        assertEquals(execution.getPhases().get(1).getId(), reopened.getReopenableInspectionId());
    }

    @Test
    void shouldNotReopen_onceApprovedOrRejected() {
        Long id = completeAll().getId();

        ChecklistExecutionDTO approved = executionService.updateStatus(id, ExecutionStatus.APPROVED);

        assertNull(approved.getReopenableInspectionId());
        assertThrows(InspectionRejectedException.class, () -> executionService.reopen(id));
        assertThrows(InvalidStatusTransitionException.class,
                () -> executionService.updateStatus(id, ExecutionStatus.REJECTED));
    }

    @Test
    void shouldNotApprove_whileInProgress() {
        Long id = executionService.startExecution(checklist(true).getId()).getId();

        assertThrows(InvalidStatusTransitionException.class,
                () -> executionService.updateStatus(id, ExecutionStatus.APPROVED));
    }

    @Test
    void shouldSearchByInspectorAndStatus() {
        ChecklistExecutionDTO approved = completeAll();
        executionService.updateStatus(approved.getId(), ExecutionStatus.APPROVED);
        ChecklistExecutionDTO open = executionService.startExecution(approved.getChecklistId());
        PageRequest page = PageRequest.of(0, 10);

        assertEquals(2, executionService.search(filter(null, null), page).getTotalElements());
        assertEquals(1, executionService.search(filter(" an ", null), page).getTotalElements());
        assertEquals(0, executionService.search(filter("Luis", null), page).getTotalElements());
        assertEquals(open.getId(), executionService.search(filter("", ExecutionStatus.IN_PROGRESS), page)
                .getContent().get(0).getId());
        assertEquals(0, executionService.search(filter("Ana", ExecutionStatus.IN_PROGRESS), page).getTotalElements());
        assertEquals(2, executionService.search(filter(null, null), PageRequest.of(0, 1)).getTotalPages());
    }

    @Test
    void shouldReturnTheExecutionsOfAListWithItsProgress() {
        Checklist checklist = checklist(true);
        ChecklistExecutionDTO execution = executionService.startExecution(checklist.getId());
        ExecutionSaveDTO headers = form();
        headers.setHeaders(Map.of(execution.getPhases().get(0).getHeaders().get(0).getId(), "1234-ABC"));
        complete(execution.getId(), execution.getPhases().get(0), headers);
        entityManager.flush();

        ChecklistExecutionDTO latest = executionService.findLatestByChecklist(List.of(checklist.getId(), 999L))
                .get(checklist.getId());

        assertEquals(1, latest.getCompletedCount());
        assertEquals(3, latest.getInspectionCount());
        assertEquals(List.of("Ana"), latest.getInspectors());
        assertEquals(1, executionService.findByChecklist(checklist.getId()).size());
    }

    @Test
    void shouldValidateTextNumberAndDateAnswers() {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-002");
        checklist.setName("Tipos");
        ChecklistVersion version = new ChecklistVersion();
        version.setVersionNumber(1);
        checklist.addVersion(version);
        version.addPhase(phase(1, "Texto", ItemType.TEXT, null));
        version.addPhase(phase(2, "Numero", ItemType.NUMBER, null));
        version.addPhase(phase(3, "Fecha", ItemType.DATE, null));
        entityManager.persistAndFlush(checklist);
        ChecklistExecutionDTO execution = executionService.startExecution(checklist.getId());
        Long id = execution.getId();
        ChecklistExecutionPhaseDTO text = execution.getPhases().get(0);
        ChecklistExecutionPhaseDTO number = execution.getPhases().get(1);
        ChecklistExecutionPhaseDTO date = execution.getPhases().get(2);
        ExecutionSaveDTO answer = form();
        answer.setItems(answers(text, "SI, con reparos"));
        complete(id, text, answer);

        answer.setItems(answers(number, "doce"));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveInspection(id, number.getId(), answer));
        answer.setItems(answers(number, "12.5"));
        complete(id, number, answer);
        answer.setItems(answers(date, "31/12/2026"));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveInspection(id, date.getId(), answer));
        answer.setItems(answers(date, "2026-12-31"));
        complete(id, date, answer);

        assertEquals("31/12/2026", executionService.findById(id).getPhases().get(2)
                .getItems().get(0).getDisplayValue());
    }

    @Test
    void shouldFillTheCharacteristicsOfEachElement() {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-003");
        checklist.setName("Elementos");
        ChecklistVersion version = new ChecklistVersion();
        version.setVersionNumber(1);
        checklist.addVersion(version);
        ChecklistListPhase phase = new ChecklistListPhase();
        phase.setCode("F1");
        phase.setName("Cabina");
        phase.setPhaseOrder(1);
        phase.setElements(List.of(new ElementDefinition("Extintor", List.of(
                new CharacteristicDefinition("Peso", "NUMBER", null, true),
                new CharacteristicDefinition("Estado", "SELECT", "Bueno-Malo", false)))));
        version.addPhase(phase);
        entityManager.persistAndFlush(checklist);
        entityManager.clear();
        ChecklistExecutionDTO execution = executionService.startExecution(checklist.getId());
        Long id = execution.getId();
        Long inspection = execution.getPhases().get(0).getId();
        ExecutionSaveDTO answer = form();
        executionService.saveInspection(id, inspection, answer);
        InspectionRejectedException noQuantity = assertThrows(InspectionRejectedException.class,
                () -> executionService.completeInspection(id, inspection));

        ExecutionSaveDTO.ElementForm element = new ExecutionSaveDTO.ElementForm();
        element.setQuantity("101");
        answer.setElements(Map.of(0, element));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveInspection(id, inspection, answer));
        element.setQuantity("2");
        element.setValues(Map.of(0, Map.of(0, "6", 1, "Regular")));
        assertThrows(InspectionRejectedException.class,
                () -> executionService.saveInspection(id, inspection, answer));
        element.setValues(Map.of(0, Map.of(0, "6", 1, "Bueno")));
        executionService.saveInspection(id, inspection, answer);
        InspectionRejectedException noWeight = assertThrows(InspectionRejectedException.class,
                () -> executionService.completeInspection(id, inspection));
        element.setValues(Map.of(1, Map.of(0, "9")));
        executionService.saveInspection(id, inspection, answer);
        executionService.completeInspection(id, inspection);
        entityManager.flush();
        entityManager.clear();

        ElementResult result = executionService.findById(id).getPhases().get(0).getElements().get(0);
        assertTrue(noQuantity.getMessage().contains("Cantidad de Extintor"));
        assertTrue(noWeight.getMessage().contains("Extintor 2: Peso"));
        assertEquals(2, result.quantity());
        assertEquals("6", result.value(0, 0));
        assertEquals("Bueno", result.value(0, 1));
        assertEquals("9", result.value(1, 0));
    }

    private ChecklistExecutionDTO completeAll() {
        ChecklistExecutionDTO execution = executionService.startExecution(checklist(true).getId());
        List<ChecklistExecutionPhaseDTO> inspections = execution.getPhases();
        ExecutionSaveDTO headers = form();
        headers.setHeaders(Map.of(inspections.get(0).getHeaders().get(0).getId(), "1234-ABC"));
        complete(execution.getId(), inspections.get(0), headers);
        ExecutionSaveDTO cabin = form();
        cabin.setItems(answers(inspections.get(1), "Malo"));
        complete(execution.getId(), inspections.get(1), cabin);
        ExecutionSaveDTO trailer = form();
        trailer.setItems(answers(inspections.get(2), "NA"));
        complete(execution.getId(), inspections.get(2), trailer);
        return executionService.findById(execution.getId());
    }

    private void complete(Long executionId, ChecklistExecutionPhaseDTO inspection, ExecutionSaveDTO form) {
        executionService.saveInspection(executionId, inspection.getId(), form);
        executionService.completeInspection(executionId, inspection.getId());
    }

    private ExecutionSaveDTO form() {
        ExecutionSaveDTO form = new ExecutionSaveDTO();
        form.setInspectorName("Ana");
        form.setInspectionDate(LocalDateTime.of(2026, 12, 13, 10, 0));
        return form;
    }

    private Map<Long, ExecutionSaveDTO.ItemForm> answers(ChecklistExecutionPhaseDTO inspection, String value) {
        Map<Long, ExecutionSaveDTO.ItemForm> answers = new LinkedHashMap<>();
        inspection.getItems().forEach(item -> {
            ExecutionSaveDTO.ItemForm answer = new ExecutionSaveDTO.ItemForm();
            answer.setValue(value);
            answers.put(item.getId(), answer);
        });
        return answers;
    }

    private Checklist checklist(boolean withHeader) {
        Checklist checklist = new Checklist();
        checklist.setCode("CT-001");
        checklist.setName("Lista");
        ChecklistVersion version = new ChecklistVersion();
        version.setVersionNumber(1);
        checklist.addVersion(version);
        if (withHeader) {
            ChecklistHeaderValue header = new ChecklistHeaderValue();
            header.setHeaderCode("MAT");
            header.setHeaderLabel("Matricula");
            header.setHeaderType("TEXT");
            header.setHeaderOrder(1);
            header.setRequired(true);
            version.addHeaderValue(header);
        }
        version.addPhase(phase(1, "Cabina", ItemType.SELECT, "Bueno-Malo"));
        version.addPhase(phase(2, "Remolque", ItemType.YES_NO_NA, null));
        return entityManager.persistAndFlush(checklist);
    }

    private ChecklistListPhase phase(int order, String name, ItemType type, String options) {
        ChecklistListPhase phase = new ChecklistListPhase();
        phase.setCode("F" + order);
        phase.setName(name);
        phase.setPhaseOrder(order);
        ChecklistItem item = new ChecklistItem();
        item.setDescription("Estado");
        item.setItemOrder(1);
        item.setItemType(type.name());
        item.setOptions(options);
        item.setRequired(true);
        phase.addItem(item);
        return phase;
    }

    private ExecutionFilterDTO filter(String inspector, ExecutionStatus status) {
        return new ExecutionFilterDTO(null, inspector, status, null, null);
    }
}
