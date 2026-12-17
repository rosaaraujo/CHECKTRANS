package es.araujo.checktrans.service;

import es.araujo.checktrans.dto.ChecklistExecutionDTO;
import es.araujo.checktrans.dto.ChecklistExecutionItemDTO;
import es.araujo.checktrans.dto.PdfFileDTO;
import es.araujo.checktrans.dto.PdfPhotoDTO;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.imageio.ImageIO;
import org.openpdf.text.Image;
import org.openpdf.text.pdf.BaseFont;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.xhtmlrenderer.pdf.ITextOutputDevice;
import org.xhtmlrenderer.pdf.ITextRenderer;

@Service
public class ExecutionPdfService {

    private static final float DOTS_PER_POINT = ITextRenderer.DEFAULT_DOTS_PER_POINT;

    private static final int DOTS_PER_PIXEL = ITextRenderer.DEFAULT_DOTS_PER_PIXEL;

    private static final List<String> FONTS =
            List.of("liberation/LiberationSans-Regular.ttf", "liberation/LiberationSans-Bold.ttf");

    private final ChecklistExecutionService executionService;

    private final SpringTemplateEngine templateEngine;

    private final MapThumbnailService mapService;

    private final Object renderLock = new Object();

    public ExecutionPdfService(ChecklistExecutionService executionService, MapThumbnailService mapService) {
        ImageIO.setUseCache(false);
        this.executionService = executionService;
        this.mapService = mapService;
        this.templateEngine = xmlTemplateEngine();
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
            Map<String, byte[]> images = new HashMap<>();
            photos.forEach((id, photo) -> images.put("photo:" + id, photo.content()));
            maps.forEach((id, map) -> images.put("map:" + id, map));
            return new PdfFileDTO(fileName(execution),
                    render(printable(templateEngine.process("basic", context)), images));
        }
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

    private byte[] render(String document, Map<String, byte[]> images) {
        ITextOutputDevice outputDevice = new ITextOutputDevice(DOTS_PER_POINT);
        ITextRenderer renderer = new ITextRenderer(DOTS_PER_POINT, DOTS_PER_PIXEL, outputDevice,
                new PdfImageUserAgent(outputDevice, DOTS_PER_PIXEL, images));
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (String font : FONTS) {
                renderer.getFontResolver().addFont(font, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            }
            renderer.setDocumentFromString(document);
            renderer.layout();
            renderer.createPDF(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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

    private static String printable(String document) {
        return document.replaceAll("[^\\t\\n\\r\\x{20}-\\x{D7FF}\\x{E000}-\\x{FFFD}\\x{10000}-\\x{10FFFF}]", "");
    }

    private static String fileName(ChecklistExecutionDTO execution) {
        return execution.getChecklistCode().replaceAll("[^A-Za-z0-9-]", "_")
                + "_" + execution.getId()
                + "_" + execution.getStartDateTime().toLocalDate()
                + ".pdf";
    }

    private static SpringTemplateEngine xmlTemplateEngine() {
        ClassLoaderTemplateResolver resolver =
                new ClassLoaderTemplateResolver(ExecutionPdfService.class.getClassLoader());
        resolver.setPrefix("pdf/");
        resolver.setSuffix(".xhtml");
        resolver.setTemplateMode(TemplateMode.XML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}
