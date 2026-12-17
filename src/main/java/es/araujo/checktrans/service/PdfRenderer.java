package es.araujo.checktrans.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import org.openpdf.text.pdf.BaseFont;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.xhtmlrenderer.pdf.ITextOutputDevice;
import org.xhtmlrenderer.pdf.ITextRenderer;

class PdfRenderer {

    static final String REGULAR_FONT = "liberation/LiberationSans-Regular.ttf";

    static final String BOLD_FONT = "liberation/LiberationSans-Bold.ttf";

    static final double DOTS_PER_MILLIMETRE = ITextRenderer.DEFAULT_DOTS_PER_POINT * 72 / 25.4;

    private static final float DOTS_PER_POINT = ITextRenderer.DEFAULT_DOTS_PER_POINT;

    private static final int DOTS_PER_PIXEL = ITextRenderer.DEFAULT_DOTS_PER_PIXEL;

    private final SpringTemplateEngine templateEngine = xmlTemplateEngine();

    byte[] render(String template, Context context, Map<String, byte[]> images) {
        ITextRenderer renderer = layout(template, context, images);
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            renderer.createPDF(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    ITextRenderer layout(String template, Context context, Map<String, byte[]> images) {
        ITextOutputDevice outputDevice = new ITextOutputDevice(DOTS_PER_POINT);
        ITextRenderer renderer = new ITextRenderer(DOTS_PER_POINT, DOTS_PER_PIXEL, outputDevice,
                new PdfImageUserAgent(outputDevice, DOTS_PER_PIXEL, images));
        try {
            for (String font : List.of(REGULAR_FONT, BOLD_FONT)) {
                renderer.getFontResolver().addFont(font, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        renderer.setDocumentFromString(printable(templateEngine.process(template, context)));
        renderer.layout();
        return renderer;
    }

    private static String printable(String document) {
        return document.replaceAll("[^\\t\\n\\r\\x{20}-\\x{D7FF}\\x{E000}-\\x{FFFD}\\x{10000}-\\x{10FFFF}]", "");
    }

    private static SpringTemplateEngine xmlTemplateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver(PdfRenderer.class.getClassLoader());
        resolver.setPrefix("pdf/");
        resolver.setSuffix(".xhtml");
        resolver.setTemplateMode(TemplateMode.XML);
        resolver.setCharacterEncoding("UTF-8");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }
}
