package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.enums.ExecutionStatus;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.ChecklistExecutionPhaseDTO;
import es.araujo.checktrans.dto.PdfFileDTO;
import es.araujo.checktrans.dto.PdfPhotoDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.dto.PdfPlacedBlockDTO;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.exception.ResourceNotFoundException;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.openpdf.text.Image;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;

@Service
public class ExecutionPdfService {

    private final ChecklistExecutionService executionService;

    private final PdfLayoutService layoutService;

    private final PdfRenderer renderer = new PdfRenderer();

    private final MapThumbnailService mapService;

    private final Object renderLock = new Object();

    public ExecutionPdfService(ChecklistExecutionService executionService, MapThumbnailService mapService,
                               PdfLayoutService layoutService) {
        ImageIO.setUseCache(false);
        this.executionService = executionService;
        this.mapService = mapService;
        this.layoutService = layoutService;
    }

    public PdfFileDTO basic(Long executionId) {
        ChecklistExecutionDTO execution = executionService.findById(executionId);
        List<ChecklistExecutionItemDTO> items = execution.getPhases().stream()
                .flatMap(phase -> phase.getItems().stream())
                .toList();
        Context context = new Context(Locale.forLanguageTag("es"));
        context.setVariable("execution", execution);
        context.setVariable("generatedAt", LocalDateTime.now());
        Map<Long, byte[]> maps = mapService.thumbnails(locations(items));
        context.setVariable("maps", maps);
        synchronized (renderLock) {
            Map<String, PdfPhotoDTO> photos = photos(items);
            context.setVariable("photos", photos);
            return new PdfFileDTO(fileName(execution), renderer.render("basic", context, images(photos, maps)));
        }
    }

    public PdfFileDTO advanced(Long executionId) {
        ChecklistExecutionDTO execution = executionService.findById(executionId);
        List<PdfPieceDTO> pieces = layoutService.findPieces(execution.getChecklistId());
        if (pieces.isEmpty()) {
            throw new ResourceNotFoundException("PdfLayout", execution.getChecklistId());
        }
        return advanced(execution, executionService.findInspectionsByListPhase(executionId), pieces);
    }

    public PdfFileDTO preview(Long checklistId, String content) {
        List<PdfPieceDTO> pieces = layoutService.read(content);
        if (pieces.isEmpty()) {
            throw new PdfLayoutException("La hoja est\u00e1 vac\u00eda");
        }
        Optional<Long> example = executionService.findExample(checklistId);
        if (example.isPresent()) {
            return advanced(executionService.findById(example.get()),
                    executionService.findInspectionsByListPhase(example.get()), pieces);
        }
        ChecklistExecutionService.BlankExecution blank = executionService.blank(checklistId);
        return advanced(blank.execution(), blank.phases(), pieces);
    }

    private PdfFileDTO advanced(ChecklistExecutionDTO execution, Map<String, ChecklistExecutionPhaseDTO> phases,
                                List<PdfPieceDTO> pieces) {
        List<ChecklistExecutionItemDTO> items = usedItems(phases, pieces);
        Map<Long, byte[]> maps = mapService.thumbnails(locations(items));
        synchronized (renderLock) {
            Map<String, PdfPhotoDTO> photos = photos(items);
            Map<String, PdfPhotoDTO> fixedImages = fixedImages(execution.getChecklistId(), pieces);
            Map<String, byte[]> images = images(photos, maps);
            fixedImages.forEach((id, image) -> images.put(PdfBlockFactory.FIXED_IMAGE + id, image.content()));
            PdfBlockFactory factory = new PdfBlockFactory(execution, phases, photos, maps, fixedImages);
            List<PdfBlockFitter.Candidate> candidates = new ArrayList<>();
            for (PdfPieceDTO piece : pieces) {
                factory.create(piece)
                        .ifPresent(block -> candidates.add(new PdfBlockFitter.Candidate(piece, block)));
            }
            List<PdfPlacedBlockDTO> placed = new PdfBlockFitter(renderer).fit(candidates, images);
            Context context = new Context(Locale.forLanguageTag("es"));
            context.setVariable("title", execution.getChecklistCode() + " - " + execution.getChecklistName());
            context.setVariable("inProgress", execution.getStatus() == ExecutionStatus.IN_PROGRESS);
            context.setVariable("shapes", pieces.stream().filter(PdfPieceDTO::drawnAsShape).toList());
            context.setVariable("pieces", placed);
            return new PdfFileDTO(fileName(execution), renderer.render("advanced", context, images));
        }
    }

    private Map<String, PdfPhotoDTO> fixedImages(Long checklistId, List<PdfPieceDTO> pieces) {
        Map<String, PdfPhotoDTO> fixed = new HashMap<>();
        layoutService.findImages(checklistId, pieces).forEach((id, content) -> {
            try {
                Image image = Image.getInstance(content);
                fixed.put(id, new PdfPhotoDTO(id, null, image.getWidth(), image.getHeight(), content));
            } catch (IOException | RuntimeException e) {
                fixed.remove(id);
            }
        });
        return fixed;
    }

    private static List<ChecklistExecutionItemDTO> usedItems(Map<String, ChecklistExecutionPhaseDTO> phases,
                                                             List<PdfPieceDTO> pieces) {
        List<ChecklistExecutionItemDTO> items = new ArrayList<>();
        phases.forEach((code, phase) -> {
            List<PdfPieceDTO> used = pieces.stream().filter(piece -> code.equals(piece.phase())).toList();
            phase.getItems().stream()
                    .filter(item -> used.stream().anyMatch(piece -> piece.type() == PdfPieceType.PHASE_TABLE
                            || piece.type() == PdfPieceType.ITEM && piece.code().equals(item.getCode())))
                    .forEach(items::add);
        });
        return items;
    }

    private static Map<String, byte[]> images(Map<String, PdfPhotoDTO> photos, Map<Long, byte[]> maps) {
        Map<String, byte[]> images = new HashMap<>();
        photos.forEach((id, photo) -> images.put("photo:" + id, photo.content()));
        maps.forEach((id, map) -> images.put("map:" + id, map));
        return images;
    }

    private static Map<Long, String> locations(List<ChecklistExecutionItemDTO> items) {
        Map<Long, String> locations = new LinkedHashMap<>();
        for (ChecklistExecutionItemDTO item : items) {
            if ("GPS".equals(item.getItemType()) && item.getValue() != null) {
                locations.put(item.getId(), item.getValue());
            }
        }
        return locations;
    }

    private Map<String, PdfPhotoDTO> photos(List<ChecklistExecutionItemDTO> items) {
        Map<String, PdfPhotoDTO> photos = new LinkedHashMap<>();
        for (ChecklistExecutionItemDTO item : items) {
            if ("PHOTO".equals(item.getItemType()) && item.getValue() != null) {
                readPhoto(item).ifPresent(photo -> photos.put(photo.id(), photo));
            }
        }
        return photos;
    }

    private Optional<PdfPhotoDTO> readPhoto(ChecklistExecutionItemDTO item) {
        try {
            byte[] content = PhotoReducer.reduce(executionService.findPhoto(Long.valueOf(item.getValue())));
            Image image = Image.getInstance(content);
            return Optional.of(new PdfPhotoDTO(item.getValue(), item.getDescription(), image.getWidth(),
                    image.getHeight(), content));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String fileName(ChecklistExecutionDTO execution) {
        return execution.getChecklistCode().replaceAll("[^A-Za-z0-9-]", "_")
                + "_" + (execution.getId() == null ? "muestra" : execution.getId())
                + "_" + execution.getStartDateTime().toLocalDate()
                + ".pdf";
    }
}
