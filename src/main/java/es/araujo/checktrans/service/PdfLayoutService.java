package es.araujo.checktrans.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import es.araujo.checktrans.domain.ChecklistVersion;
import es.araujo.checktrans.domain.PdfLayout;
import es.araujo.checktrans.domain.PdfLayoutImage;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.ChecklistEditDTO;
import es.araujo.checktrans.dto.ChecklistPhaseCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateHeaderCreateDTO;
import es.araujo.checktrans.dto.ChecklistTemplateItemCreateDTO;
import es.araujo.checktrans.dto.ElementDTO;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.dto.PdfLayoutImageDTO;
import es.araujo.checktrans.dto.PdfPartDTO;
import es.araujo.checktrans.dto.PdfPartGroupDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.dto.PdfPieceStyleDTO;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import es.araujo.checktrans.repository.ChecklistRepository;
import es.araujo.checktrans.repository.PdfLayoutImageRepository;
import es.araujo.checktrans.repository.PdfLayoutRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PdfLayoutService {

    static final int PAGE_WIDTH = 210;

    static final int PAGE_HEIGHT = 297;

    static final int MIN_SIZE = 5;

    static final int MAX_PIECES = 300;

    static final int MAX_PAGES = 1;

    static final int MAX_TEXT = 2000;

    static final int MAX_IMAGES = 20;

    private static final double MIN_LETTER = 4;

    private static final double MAX_LETTER = 40;

    private static final double MAX_BORDER = 5;

    private static final Set<String> ALIGNMENTS = Set.of("LEFT", "CENTER", "RIGHT");

    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");

    private static final Pattern IMAGE_ID = Pattern.compile("\\d{1,18}");

    private static final int MAX_NAME = 200;

    private static final long NO_IMAGE = -1L;

    private static final double TOLERANCE = 0.05;

    private static final String EMPTY = "[]";

    private static final String CHANGED = "Otra persona ha guardado el diseño mientras lo editaba. "
            + "Recargue la página para ver sus cambios antes de guardar.";

    private static final TypeReference<List<PdfPieceDTO>> PIECES = new TypeReference<>() {
    };

    private final PdfLayoutRepository layoutRepository;

    private final PdfLayoutImageRepository imageRepository;

    private final ChecklistRepository checklistRepository;

    private final ChecklistService checklistService;

    private final ObjectMapper objectMapper;

    public PdfLayoutService(PdfLayoutRepository layoutRepository, PdfLayoutImageRepository imageRepository,
                            ChecklistRepository checklistRepository, ChecklistService checklistService, ObjectMapper objectMapper) {
        this.layoutRepository = layoutRepository;
        this.imageRepository = imageRepository;
        this.checklistRepository = checklistRepository;
        this.checklistService = checklistService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PdfLayoutDTO find(Long checklistId) {
        return layoutRepository.findByChecklistId(checklistId)
                .map(layout -> new PdfLayoutDTO(layout.getRevision(), layout.getContent()))
                .orElseGet(() -> new PdfLayoutDTO(0, EMPTY));
    }

    @Transactional(readOnly = true)
    public List<PdfPieceDTO> findPieces(Long checklistId) {
        return read(find(checklistId).content());
    }

    @Transactional(readOnly = true)
    public Set<Long> findDesigned(Collection<Long> checklistIds) {
        return checklistIds.isEmpty() ? Set.of() : new HashSet<>(layoutRepository.findDesigned(checklistIds));
    }

    public PdfLayoutImageDTO addImage(Long checklistId, byte[] content) {
        if (!checklistRepository.existsById(checklistId)) {
            throw new ResourceNotFoundException("Checklist", checklistId);
        }
        if (imageRepository.countByChecklistId(checklistId) >= MAX_IMAGES) {
            throw new PdfLayoutException("No se admiten más de " + MAX_IMAGES
                    + " imágenes por lista. Guarde el diseño para descartar las que ya no usa.");
        }
        LayoutImageReducer.Reduced image = LayoutImageReducer.reduce(content);
        PdfLayoutImage saved = imageRepository.save(new PdfLayoutImage(checklistId, image.content()));
        return new PdfLayoutImageDTO(saved.getId(), image.width(), image.height());
    }

    @Transactional(readOnly = true)
    public byte[] findImage(Long checklistId, Long imageId) {
        return imageRepository.findByIdAndChecklistId(imageId, checklistId)
                .map(PdfLayoutImage::getContent)
                .orElseThrow(() -> new ResourceNotFoundException("PdfLayoutImage", imageId));
    }

    @Transactional(readOnly = true)
    public Map<String, byte[]> findImages(Long checklistId, List<PdfPieceDTO> pieces) {
        return imageRepository.findByChecklistIdAndIdIn(checklistId, usedImages(pieces)).stream()
                .collect(Collectors.toMap(image -> image.getId().toString(), PdfLayoutImage::getContent));
    }

    Map<String, String> copyImages(Long sourceId, Long checklistId, List<PdfPieceDTO> pieces) {
        imageRepository.deleteUnused(checklistId, usedImages(findPieces(checklistId)));
        Map<String, String> copies = new HashMap<>();
        findImages(sourceId, pieces).forEach((id, content) -> copies.put(id,
                imageRepository.save(new PdfLayoutImage(checklistId, content)).getId().toString()));
        return copies;
    }

    private static Set<Long> usedImages(List<PdfPieceDTO> pieces) {
        Set<Long> used = new HashSet<>(Set.of(NO_IMAGE));
        pieces.stream()
                .filter(piece -> piece.type() == PdfPieceType.IMAGE)
                .forEach(piece -> used.add(Long.valueOf(piece.code())));
        return used;
    }

    public void save(Long checklistId, PdfLayoutDTO dto) {
        List<PdfPieceDTO> pieces = read(dto.content());
        PdfLayout layout = layoutRepository.findByChecklistId(checklistId).orElse(null);
        if ((layout == null ? 0 : layout.getRevision()) != dto.revision()) {
            throw new PdfLayoutException(CHANGED);
        }
        imageRepository.deleteUnused(checklistId, usedImages(pieces));
        if (pieces.isEmpty()) {
            if (layout != null) {
                layoutRepository.delete(layout);
            }
            return;
        }
        if (layout == null) {
            layout = new PdfLayout(checklistRepository.findById(checklistId)
                    .orElseThrow(() -> new ResourceNotFoundException("Checklist", checklistId)));
        }
        layout.setRevision(dto.revision() + 1);
        layout.setContent(write(pieces));
        layout.setVersionNumber(layout.getChecklist().getCurrentVersion()
                .map(ChecklistVersion::getVersionNumber)
                .orElse(null));
        try {
            layoutRepository.saveAndFlush(layout);
        } catch (DataIntegrityViolationException e) {
            throw new PdfLayoutException(CHANGED);
        }
    }

    @Transactional(readOnly = true)
    public List<PdfPartGroupDTO> findParts(Long checklistId) {
        return parts(checklistService.findContent(checklistId));
    }

    static List<PdfPartGroupDTO> parts(ChecklistEditDTO content) {
        List<PdfPartGroupDTO> groups = new ArrayList<>();
        groups.add(new PdfPartGroupDTO("Lista y ejecución", List.of(
                part(PdfPieceType.LIST_NAME, "Nombre de la lista", "fa-heading", 190, 10),
                part(PdfPieceType.LIST_CODE, "Código de la lista", "fa-hashtag", 60, 8),
                part(PdfPieceType.LIST_VERSION, "Versión de la lista", "fa-code-branch", 40, 8),
                part(PdfPieceType.EXECUTION_NUMBER, "Número de ejecución", "fa-hashtag", 40, 8),
                part(PdfPieceType.EXECUTION_STATUS, "Estado", "fa-flag", 50, 8),
                part(PdfPieceType.EXECUTION_START, "Inicio", "fa-calendar", 50, 8),
                part(PdfPieceType.EXECUTION_END, "Fin", "fa-calendar-check", 50, 8))));
        groups.add(new PdfPartGroupDTO("Elementos fijos", List.of(
                part(PdfPieceType.TEXT, "Texto", "fa-font", 60, 10),
                part(PdfPieceType.LINE, "Línea", "fa-minus", 190, 5),
                part(PdfPieceType.BOX, "Recuadro", "fa-square", 90, 40),
                part(PdfPieceType.IMAGE, "Imagen o logotipo", "fa-image", 50, 30))));
        if (!content.getHeaders().isEmpty()) {
            groups.add(new PdfPartGroupDTO("Cabeceras", content.getHeaders().stream()
                    .map(PdfLayoutService::headerPart)
                    .toList()));
        }
        content.getPhases().forEach(phase -> groups.add(phaseGroup(phase)));
        return groups;
    }

    private static PdfPartDTO headerPart(ChecklistTemplateHeaderCreateDTO header) {
        return new PdfPartDTO(PdfPieceType.HEADER, null, header.getCode(), header.getLabel(), "fa-tag",
                90, 8, List.of());
    }

    private static PdfPartGroupDTO phaseGroup(ChecklistPhaseCreateDTO phase) {
        String code = phase.getCode();
        List<PdfPartDTO> parts = new ArrayList<>();
        if (!phase.getItems().isEmpty()) {
            parts.add(new PdfPartDTO(PdfPieceType.PHASE_TABLE, code, null, "Tabla de " + phase.getName(), "fa-table",
                    190, 60, phase.getItems().stream().map(ChecklistTemplateItemCreateDTO::getDescription).toList(),
                    IntStream.range(0, phase.getItems().size())
                            .filter(i -> isImage(phase.getItems().get(i)))
                            .boxed()
                            .toList()));
        }
        for (ElementDTO element : phase.getElements()) {
            parts.add(new PdfPartDTO(PdfPieceType.ELEMENT_TABLE, code, element.getName(),
                    "Tabla de " + element.getName(), "fa-cube", 190, 30, List.of()));
        }
        for (ChecklistTemplateItemCreateDTO item : phase.getItems()) {
            parts.add(itemPart(code, item));
        }
        parts.add(new PdfPartDTO(PdfPieceType.PHASE_INSPECTOR, code, null, "Inspector", "fa-user",
                90, 8, List.of()));
        parts.add(new PdfPartDTO(PdfPieceType.PHASE_DATE, code, null, "Fecha", "fa-calendar", 50, 8, List.of()));
        parts.add(new PdfPartDTO(PdfPieceType.PHASE_OBSERVATIONS, code, null, "Observaciones", "fa-comment",
                190, 20, List.of()));
        return new PdfPartGroupDTO(phase.getName(), parts);
    }

    private static PdfPartDTO itemPart(String phase, ChecklistTemplateItemCreateDTO item) {
        boolean image = isImage(item);
        String icon = switch (item.getItemType() == null ? "" : item.getItemType()) {
            case "PHOTO" -> "fa-camera";
            case "GPS" -> "fa-location-dot";
            default -> "fa-square-check";
        };
        return new PdfPartDTO(PdfPieceType.ITEM, phase, item.getCode(), item.getDescription(), icon,
                image ? 60 : 90, image ? 45 : 8, List.of());
    }

    private static boolean isImage(ChecklistTemplateItemCreateDTO item) {
        return "PHOTO".equals(item.getItemType()) || "GPS".equals(item.getItemType());
    }

    private static PdfPartDTO part(PdfPieceType type, String label, String icon, int width, int height) {
        return new PdfPartDTO(type, null, null, label, icon, width, height, List.of());
    }

    List<PdfPieceDTO> read(String content) {
        List<PdfPieceDTO> pieces;
        try {
            pieces = objectMapper.readValue(content == null ? "" : content, PIECES);
        } catch (JsonProcessingException e) {
            throw new PdfLayoutException("El diseño recibido no es válido");
        }
        if (pieces == null) {
            throw new PdfLayoutException("El diseño recibido no es válido");
        }
        if (pieces.size() > MAX_PIECES) {
            throw new PdfLayoutException("El diseño no puede tener más de " + MAX_PIECES + " piezas");
        }
        if (!pieces.stream().allMatch(PdfLayoutService::isValid)) {
            throw new PdfLayoutException("El diseño tiene una pieza no válida o fuera de la hoja");
        }
        return pieces;
    }

    private static boolean isValid(PdfPieceDTO piece) {
        return piece != null && piece.type() != null
                && isReference(piece.phase(), piece.type().needsPhase())
                && isReference(piece.code(), piece.type().needsCode())
                && (piece.type() != PdfPieceType.IMAGE || IMAGE_ID.matcher(piece.code()).matches())
                && isText(piece)
                && isStyle(piece.look())
                && piece.page() >= 1 && piece.page() <= MAX_PAGES
                && isInside(piece.x(), piece.width(), PAGE_WIDTH)
                && isInside(piece.y(), piece.height(), PAGE_HEIGHT);
    }

    private static boolean isText(PdfPieceDTO piece) {
        return piece.type() == PdfPieceType.TEXT
                ? piece.text() != null && piece.text().length() <= MAX_TEXT : piece.text() == null;
    }

    private static boolean isStyle(PdfPieceStyleDTO style) {
        return isBetween(style.size(), MIN_LETTER, MAX_LETTER)
                && (style.size() == null || style.size() * 2 == Math.rint(style.size() * 2))
                && isBetween(style.border(), 0, MAX_BORDER)
                && (style.align() == null || ALIGNMENTS.contains(style.align()))
                && isColor(style.color()) && isColor(style.background());
    }

    private static boolean isBetween(Double value, double min, double max) {
        return value == null || value >= min && value <= max;
    }

    private static boolean isColor(String value) {
        return value == null || COLOR.matcher(value).matches();
    }

    private static boolean isReference(String value, boolean needed) {
        return needed ? value != null && !value.isBlank() && value.length() <= MAX_NAME : value == null;
    }

    private static boolean isInside(double start, double size, int limit) {
        return start >= 0 && size >= MIN_SIZE && start + size <= limit + TOLERANCE;
    }

    String write(List<PdfPieceDTO> pieces) {
        try {
            return objectMapper.writerFor(PIECES).writeValueAsString(pieces);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
