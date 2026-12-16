package es.araujo.checktrans.service;

import es.araujo.checktrans.dto.PdfBlockDTO;
import es.araujo.checktrans.dto.PdfPieceDTO;
import es.araujo.checktrans.dto.PdfPlacedBlockDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.layout.SharedContext;
import org.xhtmlrenderer.render.Box;

class PdfBlockFitter {

    static final double TEXT_SIZE = 9.5;

    static final double HEADING_SIZE = 14;

    static final double MIN_SIZE = 4;

    private static final double STEP = 0.5;

    private static final double LINE = MIN_SIZE * 1.35 * 25.4 / 72;

    private static final double CUT_NOTE = 3.2;

    private static final double IMAGE_TEXT_SHARE = 0.4;

    private static final double TOLERANCE = 0.2;

    private final PdfRenderer renderer;

    PdfBlockFitter(PdfRenderer renderer) {
        this.renderer = renderer;
    }

    record Candidate(PdfPieceDTO piece, PdfBlockDTO block) {

        double height() {
            double height = PdfPlacedBlockDTO.innerHeight(piece);
            if (block.hasImage() && block.value().text() == null && block.label() == null
                    && block.observations() == null) {
                return height;
            }
            return block.hasImage() ? height * IMAGE_TEXT_SHARE : height;
        }
    }

    record Sample(String id, PdfBlockDTO block, double fontSize, double width, String look, String rowId) {

        public String box() {
            return String.format(Locale.ROOT, "width: %.2fmm; font-size: %.1fpt", width, fontSize) + look;
        }
    }

    List<PdfPlacedBlockDTO> fit(List<Candidate> candidates, Map<String, byte[]> images) {
        List<Sample> samples = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            Candidate candidate = candidates.get(i);
            for (double size = firstSize(candidate); size >= MIN_SIZE; size -= STEP) {
                samples.add(new Sample(id(i, size), candidate.block(), size,
                        PdfPlacedBlockDTO.innerWidth(candidate.piece()),
                        candidate.piece().look().text(candidate.block().heading()), size == MIN_SIZE ? "row-" + i + "-" : null));
            }
        }
        Context context = new Context(Locale.forLanguageTag("es"));
        context.setVariable("samples", samples);
        SharedContext boxes = renderer.layout("measure", context, images).getSharedContext();
        List<PdfPlacedBlockDTO> placed = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            placed.add(place(i, candidates.get(i), boxes));
        }
        return placed;
    }

    private static PdfPlacedBlockDTO place(int index, Candidate candidate, SharedContext boxes) {
        for (double size = firstSize(candidate); size >= MIN_SIZE; size -= STEP) {
            double height = height(boxes.getBoxById(id(index, size)));
            if (height <= candidate.height() + TOLERANCE) {
                return new PdfPlacedBlockDTO(candidate.piece(), candidate.block(), size, height, allRows(candidate),
                        false);
            }
        }
        if (candidate.block().table() != null) {
            return new PdfPlacedBlockDTO(candidate.piece(), candidate.block(), MIN_SIZE, candidate.height(),
                    visibleRows(index, candidate, boxes), true);
        }
        double lines = Math.max(1, Math.floor((candidate.height() - CUT_NOTE) / LINE));
        return new PdfPlacedBlockDTO(candidate.piece(), candidate.block(), MIN_SIZE, lines * LINE, 0, true);
    }

    private static int visibleRows(int index, Candidate candidate, SharedContext boxes) {
        int top = boxes.getBoxById(id(index, MIN_SIZE)).getAbsY();
        int rows = 0;
        while (rows < allRows(candidate)) {
            Box row = boxes.getBoxById("row-" + index + "-" + rows);
            double bottom = (row.getAbsY() + row.getHeight() - top) / PdfRenderer.DOTS_PER_MILLIMETRE;
            if (bottom > candidate.height() - CUT_NOTE) {
                break;
            }
            rows++;
        }
        return rows;
    }

    private static int allRows(Candidate candidate) {
        return candidate.block().table() == null ? 0 : candidate.block().table().rows().size();
    }

    private static double firstSize(Candidate candidate) {
        Double chosen = candidate.piece().look().size();
        if (chosen != null) {
            return chosen;
        }
        return candidate.block().heading() ? HEADING_SIZE : TEXT_SIZE;
    }

    private static double height(Box box) {
        return box.getHeight() / PdfRenderer.DOTS_PER_MILLIMETRE;
    }

    private static String id(int index, double size) {
        return "sample-" + index + "-" + Math.round(size * 10);
    }
}
