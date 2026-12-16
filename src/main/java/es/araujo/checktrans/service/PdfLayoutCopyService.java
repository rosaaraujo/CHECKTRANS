package es.araujo.checktrans.service;

import es.araujo.checktrans.domain.Checklist;
import es.araujo.checktrans.domain.PdfLayout;
import es.araujo.checktrans.domain.enums.PdfPieceType;
import es.araujo.checktrans.dto.PdfLayoutCopyDTO;
import es.araujo.checktrans.dto.PdfLayoutDTO;
import es.araujo.checktrans.dto.PdfLayoutSourceDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.exception.PdfLayoutException;
import es.araujo.checktrans.repository.PdfLayoutRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PdfLayoutCopyService {

    private final PdfLayoutRepository layoutRepository;

    private final PdfLayoutService layoutService;

    public PdfLayoutCopyService(PdfLayoutRepository layoutRepository, PdfLayoutService layoutService) {
        this.layoutRepository = layoutRepository;
        this.layoutService = layoutService;
    }

    @Transactional(readOnly = true)
    public List<PdfLayoutSourceDTO> findSources(Long checklistId) {
        return layoutRepository.findSources(checklistId);
    }

    public PdfLayoutCopyDTO copy(Long checklistId, Long sourceId) {
        PdfLayout source = checklistId.equals(sourceId) ? null
                : layoutRepository.findByChecklistId(sourceId).orElse(null);
        if (source == null) {
            throw new PdfLayoutException("La lista elegida no tiene diseño que copiar");
        }
        Set<PdfPartKey> parts = layoutService.findParts(checklistId).stream()
                .flatMap(group -> group.parts().stream())
                .map(PdfPartKey::of)
                .collect(Collectors.toSet());
        List<PdfPieceDTO> pieces = layoutService.findPieces(sourceId);
        List<PdfPieceDTO> matching = pieces.stream()
                .filter(piece -> piece.type().isFixed() || parts.contains(PdfPartKey.of(piece)))
                .toList();
        Map<String, String> images = layoutService.copyImages(sourceId, checklistId, matching);
        List<PdfPieceDTO> copied = new ArrayList<>();
        for (PdfPieceDTO piece : matching) {
            if (piece.type() != PdfPieceType.IMAGE) {
                copied.add(piece);
            } else if (images.containsKey(piece.code())) {
                copied.add(piece.withCode(images.get(piece.code())));
            }
        }
        Checklist checklist = source.getChecklist();
        return new PdfLayoutCopyDTO(
                new PdfLayoutDTO(layoutService.find(checklistId).revision(), layoutService.write(copied)),
                checklist.getCode() + " - " + checklist.getName(), copied.size(), pieces.size() - copied.size());
    }
}
