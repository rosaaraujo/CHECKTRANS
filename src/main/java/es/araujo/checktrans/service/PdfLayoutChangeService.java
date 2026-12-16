package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.ChecklistVersion;
import es.araujo.checktrans.domain.PdfLayout;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.PdfLayoutChangesDTO;
import es.araujo.checktrans.dto.PdfPartDTO;
import es.araujo.checktrans.dto.PdfPartGroupDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.repository.PdfLayoutRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PdfLayoutChangeService {

    private final PdfLayoutRepository layoutRepository;

    private final PdfLayoutService layoutService;

    private final ChecklistService checklistService;

    public PdfLayoutChangeService(PdfLayoutRepository layoutRepository, PdfLayoutService layoutService,
                                  ChecklistService checklistService) {
        this.layoutRepository = layoutRepository;
        this.layoutService = layoutService;
        this.checklistService = checklistService;
    }

    public Optional<PdfLayoutChangesDTO> find(Long checklistId) {
        PdfLayout layout = layoutRepository.findByChecklistId(checklistId).orElse(null);
        if (layout == null || layout.getVersionNumber() == null) {
            return Optional.empty();
        }
        Integer current = layout.getChecklist().getCurrentVersion()
                .map(ChecklistVersion::getVersionNumber)
                .orElse(null);
        if (current == null || current.equals(layout.getVersionNumber())) {
            return Optional.empty();
        }
        return compare(layout.getVersionNumber(), current, layoutService.findPieces(checklistId),
                PdfLayoutService.parts(checklistService.findVersionContent(checklistId, layout.getVersionNumber())),
                layoutService.findParts(checklistId));
    }

    private static Optional<PdfLayoutChangesDTO> compare(int designedVersion, int currentVersion,
                                                         List<PdfPieceDTO> pieces, List<PdfPartGroupDTO> before,
                                                         List<PdfPartGroupDTO> now) {
        Map<PdfPartKey, String> namesBefore = names(before);
        Map<PdfPartKey, String> namesNow = names(now);
        Set<String> phasesBefore = namesBefore.keySet().stream()
                .filter(key -> key.phase() != null)
                .map(PdfPartKey::phase)
                .collect(Collectors.toSet());
        Set<PdfPartKey> placed = pieces.stream().map(PdfPartKey::of).collect(Collectors.toSet());

        List<PdfPartDTO> newParts = new ArrayList<>();
        Set<String> newNames = new LinkedHashSet<>();
        for (PdfPartGroupDTO group : now) {
            for (PdfPartDTO part : group.parts()) {
                PdfPartKey key = PdfPartKey.of(part);
                if (namesBefore.containsKey(key) || placed.contains(key) || isInPlacedTable(key, placed)) {
                    continue;
                }
                newParts.add(part);
                if (key.phase() != null && !phasesBefore.contains(key.phase())) {
                    newNames.add("Fase " + group.name());
                } else if (key.type() != PdfPieceType.ITEM || namesBefore.containsKey(key.table())) {
                    newNames.add(namesNow.get(key));
                }
            }
        }
        List<String> missingNames = pieces.stream()
                .filter(piece -> !piece.type().isFixed())
                .map(PdfPartKey::of)
                .filter(key -> !namesNow.containsKey(key))
                .map(key -> namesBefore.getOrDefault(key, key.code() != null ? key.code() : key.phase()))
                .distinct()
                .toList();
        if (newNames.isEmpty() && missingNames.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new PdfLayoutChangesDTO(designedVersion, currentVersion, newParts,
                List.copyOf(newNames), missingNames));
    }

    private static boolean isInPlacedTable(PdfPartKey key, Set<PdfPartKey> placed) {
        return key.type() == PdfPieceType.ITEM && placed.contains(key.table());
    }

    private static Map<PdfPartKey, String> names(List<PdfPartGroupDTO> groups) {
        Map<PdfPartKey, String> names = new HashMap<>();
        for (PdfPartGroupDTO group : groups) {
            for (PdfPartDTO part : group.parts()) {
                boolean complete = part.phase() == null || part.type() == PdfPieceType.PHASE_TABLE;
                names.put(PdfPartKey.of(part), complete ? part.label() : part.label() + " · " + group.name());
            }
        }
        return names;
    }
}
