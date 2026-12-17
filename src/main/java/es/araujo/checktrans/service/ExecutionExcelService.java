package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionHeaderDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.ExcelFileDTO;
import es.araujo.checktrans.exception.ExcelExportException;
import es.araujo.checktrans.exception.InvalidParameterException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.service.ExcelSheet.Column;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.dhatim.fastexcel.Workbook;
import org.springframework.stereotype.Service;

@Service
public class ExecutionExcelService {

    public static final int MAX_EXECUTIONS = 200;

    private static final String APPLICATION = "CHECKTRANS";

    private static final String APPLICATION_VERSION = "1.0";

    private static final Column EXECUTION = new Column("Ejecución", 11);

    private static final Column LIST_CODE = new Column("Código de lista", 18);

    private static final Column PHASE = new Column("Fase", 24);

    private static final Column OBSERVATIONS = new Column("Observaciones", 50);

    private static final List<Column> TOTALS = List.of(new Column("SI", 8), new Column("NO", 8),
            new Column("NA", 8), new Column("Sin respuesta", 15));

    private final ChecklistExecutionService executionService;

    private final Object exportLock = new Object();

    public ExecutionExcelService(ChecklistExecutionService executionService) {
        this.executionService = executionService;
    }

    public ExcelFileDTO export(Collection<Long> executionIds) {
        Set<Long> ids = new LinkedHashSet<>(executionIds);
        if (ids.isEmpty()) {
            throw new ExcelExportException("Marque al menos una ejecución para descargar el Excel");
        }
        if (ids.size() > MAX_EXECUTIONS) {
            throw new ExcelExportException("El Excel admite " + MAX_EXECUTIONS + " ejecuciones como máximo y hay "
                    + ids.size() + " marcadas");
        }
        synchronized (exportLock) {
            List<ChecklistExecutionDTO> executions = executionService.findByIds(ids);
            if (executions.isEmpty()) {
                throw new ExcelExportException("Las ejecuciones marcadas ya no existen");
            }
            return new ExcelFileDTO(fileName(executions), write(executions));
        }
    }

    public ExcelFileDTO exportComplete(Collection<Long> executionIds) {
        Set<Long> ids = executionIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (ids.isEmpty() || ids.size() > MAX_EXECUTIONS) {
            throw new InvalidParameterException("ids", "indique entre 1 y " + MAX_EXECUTIONS + " ejecuciones");
        }
        List<Long> missing = executionService.findMissing(ids);
        if (!missing.isEmpty()) {
            throw new ResourceNotFoundException("No existen estas ejecuciones: " + missing.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(", ")));
        }
        return export(ids);
    }

    private static byte[] write(List<ChecklistExecutionDTO> executions) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (Workbook workbook = new Workbook(output, APPLICATION, APPLICATION_VERSION)) {
            workbook.setGlobalDefaultFont("Calibri", 11);
            writeExecutions(workbook, executions);
            writePhases(workbook, executions);
            writeItems(workbook, executions);
            writeElements(workbook, executions);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return output.toByteArray();
    }

    private static void writeExecutions(Workbook workbook, List<ChecklistExecutionDTO> executions) {
        Map<String, String> headers = new LinkedHashMap<>();
        executions.forEach(execution -> headersByColumn(execution)
                .forEach((key, header) -> headers.putIfAbsent(key, header.getHeaderLabel())));
        List<Column> columns = new ArrayList<>(List.of(EXECUTION, LIST_CODE, new Column("Lista", 36),
                new Column("Versión", 9), new Column("Estado", 13), new Column("Inicio", 17), new Column("Fin", 17)));
        headers.values().forEach(label -> columns.add(new Column(label, 22)));
        columns.addAll(TOTALS);

        ExcelSheet sheet = new ExcelSheet(workbook, "Ejecuciones", columns);
        for (ChecklistExecutionDTO execution : executions) {
            start(sheet, execution)
                    .text(execution.getChecklistName())
                    .number(execution.getVersionNumber())
                    .text(status(execution.getStatus()))
                    .dateTime(execution.getStartDateTime())
                    .dateTime(execution.getEndDateTime());
            Map<String, ChecklistExecutionHeaderDTO> values = headersByColumn(execution);
            for (String key : headers.keySet()) {
                ChecklistExecutionHeaderDTO header = values.get(key);
                if (header == null) {
                    sheet.skip();
                } else {
                    sheet.typed(header.getHeaderType(), header.getValue());
                }
            }
            writeTotals(sheet, execution.getPhases().stream().flatMap(phase -> phase.getItems().stream()).toList());
        }
        sheet.finish();
    }

    private static void writePhases(Workbook workbook, List<ChecklistExecutionDTO> executions) {
        List<Column> columns = new ArrayList<>(List.of(EXECUTION, LIST_CODE, new Column("Orden", 8), PHASE,
                new Column("Inspector", 24), new Column("Fecha", 17), new Column("Completada", 17),
                new Column("Completada por", 24)));
        columns.addAll(TOTALS);
        columns.add(OBSERVATIONS);
        ExcelSheet sheet = new ExcelSheet(workbook, "Fases", columns);
        for (ChecklistExecutionDTO execution : executions) {
            for (ChecklistExecutionPhaseDTO phase : execution.getPhases()) {
                start(sheet, execution)
                        .number(phase.getPhaseOrder())
                        .text(phase.getName())
                        .text(phase.getInspectorName())
                        .dateTime(phase.getInspectionDate())
                        .dateTime(phase.getCompletedAt())
                        .text(phase.getCompletedByName());
                writeTotals(sheet, phase.getItems());
                sheet.text(phase.getObservations());
            }
        }
        sheet.finish();
    }

    private static void writeItems(Workbook workbook, List<ChecklistExecutionDTO> executions) {
        ExcelSheet sheet = new ExcelSheet(workbook, "Items", List.of(EXECUTION, LIST_CODE, PHASE,
                new Column("Orden", 8), new Column("Código de item", 17), new Column("Descripción", 55),
                new Column("Resultado", 24), OBSERVATIONS, new Column("Inspector", 24), new Column("Fecha", 17)));
        for (ChecklistExecutionDTO execution : executions) {
            for (ChecklistExecutionPhaseDTO phase : execution.getPhases()) {
                for (ChecklistExecutionItemDTO item : phase.getItems()) {
                    start(sheet, execution)
                            .text(phase.getName())
                            .number(item.getItemOrder())
                            .text(item.getCode())
                            .text(item.getDescription());
                    writeResult(sheet, item);
                    sheet.text(item.getObservations())
                            .text(phase.getInspectorName())
                            .dateTime(phase.getInspectionDate());
                }
            }
        }
        sheet.finish();
    }

    private static void writeResult(ExcelSheet sheet, ChecklistExecutionItemDTO item) {
        if (item.getValue() == null) {
            sheet.colored("Sin respuesta", ExcelSheet.GREY, false);
        } else if (item.isYesNo()) {
            String color = switch (item.getValue()) {
                case "SI" -> ExcelSheet.GREEN;
                case "NO" -> ExcelSheet.RED;
                default -> ExcelSheet.GREY;
            };
            sheet.colored(item.getValue(), color, true);
        } else if ("PHOTO".equals(item.getItemType())) {
            sheet.text("Foto adjunta");
        } else if ("GPS".equals(item.getItemType())) {
            sheet.link(item.getCoordinates(), item.getMapUrl());
        } else {
            sheet.typed(item.getItemType(), item.getValue());
        }
    }

    private static void writeElements(Workbook workbook, List<ChecklistExecutionDTO> executions) {
        boolean none = executions.stream()
                .flatMap(execution -> execution.getPhases().stream())
                .allMatch(phase -> phase.getElements().isEmpty());
        if (none) {
            return;
        }
        ExcelSheet sheet = new ExcelSheet(workbook, "Elementos", List.of(EXECUTION, LIST_CODE, PHASE,
                new Column("Elemento", 24), new Column("Unidad", 9), new Column("Característica", 24),
                new Column("Valor", 30)));
        for (ChecklistExecutionDTO execution : executions) {
            for (ChecklistExecutionPhaseDTO phase : execution.getPhases()) {
                for (ElementResult element : phase.getElements()) {
                    writeElement(sheet, execution, phase, element);
                }
            }
        }
        sheet.finish();
    }

    private static void writeElement(ExcelSheet sheet, ChecklistExecutionDTO execution,
                                     ChecklistExecutionPhaseDTO phase, ElementResult element) {
        int quantity = element.quantity() == null ? 0 : element.quantity();
        if (quantity == 0) {
            start(sheet, execution).text(phase.getName()).text(element.name()).skip().skip()
                    .colored(element.quantity() == null ? "Cantidad sin indicar" : "0 unidades",
                            ExcelSheet.GREY, false);
            return;
        }
        for (int unit = 0; unit < quantity; unit++) {
            for (int i = 0; i < element.characteristics().size(); i++) {
                CharacteristicDefinition characteristic = element.characteristics().get(i);
                start(sheet, execution).text(phase.getName()).text(element.name())
                        .number(unit + 1)
                        .text(characteristic.name())
                        .typed(characteristic.type(), element.value(unit, i));
            }
        }
    }

    private static ExcelSheet start(ExcelSheet sheet, ChecklistExecutionDTO execution) {
        return sheet.newRow().number(execution.getId()).text(execution.getChecklistCode());
    }

    private static void writeTotals(ExcelSheet sheet, List<ChecklistExecutionItemDTO> items) {
        for (String answer : List.of("SI", "NO", "NA")) {
            sheet.number(items.stream().filter(item -> item.isYesNo() && answer.equals(item.getValue())).count());
        }
        sheet.number(items.stream().filter(item -> item.getValue() == null).count());
    }

    private static Map<String, ChecklistExecutionHeaderDTO> headersByColumn(ChecklistExecutionDTO execution) {
        Map<String, Integer> repeated = new HashMap<>();
        Map<String, ChecklistExecutionHeaderDTO> headers = new LinkedHashMap<>();
        for (ChecklistExecutionPhaseDTO phase : execution.getPhases()) {
            for (ChecklistExecutionHeaderDTO header : phase.getHeaders()) {
                String label = header.getHeaderLabel().trim().toLowerCase(Locale.ROOT);
                headers.put(label + '\n' + repeated.merge(label, 1, Integer::sum), header);
            }
        }
        return headers;
    }

    private static String status(ExecutionStatus status) {
        return switch (status) {
            case IN_PROGRESS -> "En curso";
            case COMPLETED -> "Completada";
            case APPROVED -> "Aprobada";
            case REJECTED -> "Rechazada";
        };
    }

    private static String fileName(List<ChecklistExecutionDTO> executions) {
        return executions.size() == 1 ? ExecutionFileName.of(executions.get(0), ".xlsx")
                : "ejecuciones_" + LocalDate.now() + ".xlsx";
    }
}
