package es.araujo.checktrans.dto;

import java.util.List;

public record PdfLayoutChangesDTO(int designedVersion, int currentVersion, List<PdfPartDTO> newParts,
                                  List<String> newNames, List<String> missingNames) {
}
