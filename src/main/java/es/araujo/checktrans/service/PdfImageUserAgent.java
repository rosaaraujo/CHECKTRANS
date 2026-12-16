package es.araujo.checktrans.service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Map;
import org.xhtmlrenderer.pdf.ITextOutputDevice;
import org.xhtmlrenderer.pdf.ITextUserAgent;

class PdfImageUserAgent extends ITextUserAgent {

    private static final String LIBRARY_SCHEME = "jar:";

    private final Map<String, byte[]> images;

    PdfImageUserAgent(ITextOutputDevice outputDevice, int dotsPerPixel, Map<String, byte[]> images) {
        super(outputDevice, dotsPerPixel);
        this.images = images;
    }

    @Override
    public String resolveURI(String uri) {
        return uri;
    }

    @Override
    protected InputStream resolveAndOpenStream(String uri) {
        if (uri == null) {
            return null;
        }
        if (images.containsKey(uri)) {
            return new ByteArrayInputStream(images.get(uri));
        }
        return uri.startsWith(LIBRARY_SCHEME) ? super.resolveAndOpenStream(uri) : null;
    }
}
