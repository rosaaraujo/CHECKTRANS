package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.CharacteristicDefinition;
import es.araujo.checktrans.domain.ElementResult;
import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.PdfBlockDTO;
import es.araujo.checktrans.dto.PdfCellDTO;
import es.araujo.checktrans.dto.PdfPhotoDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.dto.PdfTableDTO;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

class PdfBlockFactory {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    static final String FIXED_IMAGE = "fixed:";

    private static final String NOTHING = "-";

    private static final int MAP_WIDTH = MapThumbnailService.WIDTH;

    private static final int MAP_HEIGHT = MapThumbnailService.HEIGHT;

    private final ChecklistExecutionDTO execution;

    private final Map<String, ChecklistExecutionPhaseDTO> phases;

    private final Map<String, PdfPhotoDTO> photos;

    private final Map<Long, byte[]> maps;

    private final Map<String, PdfPhotoDTO> fixedImages;

    PdfBlockFactory(ChecklistExecutionDTO execution, Map<String, ChecklistExecutionPhaseDTO> phases,
                    Map<String, PdfPhotoDTO> photos, Map<Long, byte[]> maps,
                    Map<String, PdfPhotoDTO> fixedImages) {
        this.execution = execution;
        this.phases = phases;
        this.photos = photos;
        this.maps = maps;
        this.fixedImages = fixedImages;
    }

    Optional<PdfBlockDTO> create(PdfPieceDTO piece) {
        Optional<PdfBlockDTO> block = content(piece);
        return piece.look().hidesLabel() ? block.map(PdfBlockDTO::withoutLabel) : block;
    }

    private Optional<PdfBlockDTO> content(PdfPieceDTO piece) {
        if (piece.type().needsPhase()) {
            ChecklistExecutionPhaseDTO phase = phases.get(piece.phase());
            return phase == null ? Optional.empty() : phaseBlock(piece, phase);
        }
        return switch (piece.type()) {
            case LIST_NAME -> Optional.of(new PdfBlockDTO("Nombre de la lista", null,
                    PdfCellDTO.of(execution.getChecklistName()), null, null, true));
            case LIST_CODE -> simple("Código", execution.getChecklistCode());
            case LIST_VERSION -> simple("Versión", String.valueOf(execution.getVersionNumber()));
            case EXECUTION_NUMBER -> simple("Ejecución", Objects.toString(execution.getId(), null));
            case EXECUTION_STATUS -> simple("Estado", statusName(execution.getStatus()));
            case EXECUTION_START -> simple("Inicio", date(execution.getStartDateTime()));
            case EXECUTION_END -> simple("Fin", date(execution.getEndDateTime()));
            case HEADER -> header(piece.code());
            case TEXT -> piece.text().isBlank() ? Optional.empty()
                    : Optional.of(PdfBlockDTO.text("Texto", null, PdfCellDTO.of(piece.text()), null));
            case IMAGE -> Optional.ofNullable(fixedImages.get(piece.code()))
                    .map(image -> PdfBlockDTO.text("Imagen", null, new PdfCellDTO(null, null, null, null,
                            FIXED_IMAGE + image.id(), image.width(), image.height(), null), null));
            default -> Optional.empty();
        };
    }

    private Optional<PdfBlockDTO> header(String code) {
        return execution.getPhases().stream()
                .flatMap(phase -> phase.getHeaders().stream())
                .filter(header -> code.equals(header.getHeaderCode()))
                .findFirst()
                .flatMap(header -> simple(header.getHeaderLabel(), header.getDisplayValue()));
    }

    private Optional<PdfBlockDTO> phaseBlock(PdfPieceDTO piece, ChecklistExecutionPhaseDTO phase) {
        boolean pending = isPending(phase);
        return switch (piece.type()) {
            case PHASE_INSPECTOR -> named("Inspector", phase, phase.getInspectorName());
            case PHASE_DATE -> named("Fecha", phase, phase.isCompleted() ? date(phase.getInspectionDate()) : null);
            case PHASE_OBSERVATIONS -> named("Observaciones", phase, phase.getObservations());
            case PHASE_TABLE -> Optional.of(pending ? pendingBlock(phase.getName())
                    : PdfBlockDTO.table(phase.getName(), phase.getName(), itemsTable(phase)));
            case ITEM -> phase.getItems().stream()
                    .filter(item -> piece.code().equals(item.getCode()))
                    .findFirst()
                    .map(item -> pending ? pendingBlock(item.getDescription())
                            : PdfBlockDTO.text(item.getDescription(), item.getDescription(), answer(item),
                                    blankToNull(item.getObservations())));
            case ELEMENT_TABLE -> phase.getElements().stream()
                    .filter(element -> piece.code().equals(element.name()))
                    .findFirst()
                    .map(element -> pending ? pendingBlock(element.name()) : elementBlock(element));
            default -> Optional.empty();
        };
    }

    private boolean isPending(ChecklistExecutionPhaseDTO phase) {
        return !phase.isCompleted() && !Objects.equals(phase.getId(), execution.getCurrentInspectionId());
    }

    private static PdfBlockDTO pendingBlock(String name) {
        return PdfBlockDTO.text(name, name, PdfCellDTO.styled("Pendiente de rellenar", "empty"), null);
    }

    private static Optional<PdfBlockDTO> simple(String label, String value) {
        return Optional.of(PdfBlockDTO.text(label, label, PdfCellDTO.of(orNothing(value)), null));
    }

    private static Optional<PdfBlockDTO> named(String label, ChecklistExecutionPhaseDTO phase, String value) {
        return Optional.of(PdfBlockDTO.text(label + " · " + phase.getName(), label,
                PdfCellDTO.of(orNothing(value)), null));
    }

    private PdfTableDTO itemsTable(ChecklistExecutionPhaseDTO phase) {
        List<List<PdfCellDTO>> rows = new ArrayList<>();
        for (ChecklistExecutionItemDTO item : phase.getItems()) {
            rows.add(List.of(PdfCellDTO.of(String.valueOf(item.getItemOrder())), PdfCellDTO.of(item.getDescription()),
                    answer(item), PdfCellDTO.of(item.getObservations())));
        }
        return new PdfTableDTO(List.of(new PdfTableDTO.Column("N.º", 7),
                new PdfTableDTO.Column("Descripción", null), new PdfTableDTO.Column("Resultado", 24),
                new PdfTableDTO.Column("Observaciones", 27)), rows);
    }

    private static PdfBlockDTO elementBlock(ElementResult element) {
        if (element.quantity() == null) {
            return PdfBlockDTO.text(element.name(), element.name(), PdfCellDTO.styled("sin indicar", "empty"), null);
        }
        if (element.quantity() == 0) {
            return PdfBlockDTO.text(element.name(), element.name(), PdfCellDTO.of("0"), null);
        }
        List<PdfTableDTO.Column> columns = new ArrayList<>();
        columns.add(new PdfTableDTO.Column("N.º", 10));
        for (CharacteristicDefinition characteristic : element.characteristics()) {
            columns.add(new PdfTableDTO.Column(characteristic.name(), null));
        }
        List<List<PdfCellDTO>> rows = new ArrayList<>();
        for (int unit = 0; unit < element.quantity(); unit++) {
            List<PdfCellDTO> row = new ArrayList<>();
            row.add(PdfCellDTO.of(String.valueOf(unit + 1)));
            for (int c = 0; c < element.characteristics().size(); c++) {
                row.add(PdfCellDTO.of(orNothing(element.display(unit, c))));
            }
            rows.add(row);
        }
        return PdfBlockDTO.table(element.name(), element.name() + ": " + element.quantity(),
                new PdfTableDTO(columns, rows));
    }

    private PdfCellDTO answer(ChecklistExecutionItemDTO item) {
        if (item.getValue() == null) {
            return PdfCellDTO.styled("Sin respuesta", "empty");
        }
        if ("PHOTO".equals(item.getItemType())) {
            PdfPhotoDTO photo = photos.get(item.getValue());
            return photo == null ? PdfCellDTO.styled("Foto no disponible", "empty")
                    : new PdfCellDTO(null, null, null, null, "photo:" + photo.id(), photo.width(), photo.height(),
                            null);
        }
        if ("GPS".equals(item.getItemType())) {
            boolean hasMap = maps.containsKey(item.getId());
            return new PdfCellDTO(item.getCoordinates(), null, "Precisión: " + item.getAccuracy() + " m",
                    item.getMapUrl(), hasMap ? "map:" + item.getId() : null, MAP_WIDTH, MAP_HEIGHT,
                    hasMap ? "© OpenStreetMap contributors" : null);
        }
        if (item.isYesNo()) {
            return PdfCellDTO.styled(item.getValue(), switch (item.getValue()) {
                case "SI" -> "si";
                case "NO" -> "no";
                default -> "na";
            });
        }
        return PdfCellDTO.of(item.getDisplayValue());
    }

    private static String statusName(ExecutionStatus status) {
        return switch (status) {
            case IN_PROGRESS -> "En curso";
            case COMPLETED -> "Completada";
            case APPROVED -> "Aprobada";
            case REJECTED -> "Rechazada";
        };
    }

    private static String date(LocalDateTime value) {
        return value == null ? null : value.format(DATE);
    }

    private static String orNothing(String value) {
        return value == null || value.isBlank() ? NOTHING : value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
