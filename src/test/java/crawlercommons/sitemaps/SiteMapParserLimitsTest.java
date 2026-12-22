/**
 * Copyright 2016 Crawler-Commons
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *     http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package crawlercommons.sitemaps;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;

import org.junit.jupiter.api.Test;

import crawlercommons.sitemaps.extension.Extension;
import crawlercommons.sitemaps.extension.ExtensionMetadata;

/**
 * Test that the limits on the number of URLs and the size of a sitemap are
 * enforced, see {@link SiteMapParser#setMaxUrls(int)} and
 * {@link SiteMapParser#setMaxBytes(long)}, and that overlong URLs are skipped,
 * see {@link SiteMapParser#setMaxUrlLength(int)}.
 */
public class SiteMapParserLimitsTest {

    private static final String XML_DECLARATION = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";

    /**
     * Generate a document containing the given number of items.
     * 
     * @param header
     *            content preceding the items
     * @param item
     *            format of a single item, <code>%d</code> is replaced by the
     *            number of the item
     * @param footer
     *            content following the items
     * @param numItems
     *            number of items
     */
    private byte[] generate(String header, String item, String footer, int numItems) {
        StringBuilder sb = new StringBuilder(header);
        for (int i = 0; i < numItems; i++) {
            sb.append(String.format(Locale.ROOT, item, i));
        }
        sb.append(footer);
        return sb.toString().getBytes(UTF_8);
    }

    private byte[] getXmlSitemap(int numUrls) {
        return generate(XML_DECLARATION + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n", //
                        " <url><loc>http://www.example.com/page%d.html</loc></url>\n", "</urlset>", numUrls);
    }

    private byte[] getXmlSitemapIndex(int numSitemaps) {
        return generate(XML_DECLARATION + "<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n", //
                        " <sitemap><loc>http://www.example.com/sitemap%d.xml</loc></sitemap>\n", "</sitemapindex>", numSitemaps);
    }

    private byte[] getRssFeed(int numItems) {
        return generate(XML_DECLARATION + "<rss version=\"2.0\">\n<channel>\n<title>Test</title>\n<link>http://www.example.com/</link>\n", //
                        " <item><link>http://www.example.com/page%d.html</link></item>\n", "</channel>\n</rss>", numItems);
    }

    private byte[] getAtomFeed(int numEntries) {
        return generate(XML_DECLARATION + "<feed xmlns=\"http://www.w3.org/2005/Atom\">\n<title>Test</title>\n", //
                        " <entry><link href=\"http://www.example.com/page%d.html\"/></entry>\n", "</feed>", numEntries);
    }

    private byte[] getTextSitemap(int numUrls) {
        return generate("", "http://www.example.com/page%d.html\n", "", numUrls);
    }

    private byte[] gzip(byte[] content) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bytes)) {
            gz.write(content);
        }
        return bytes.toByteArray();
    }

    private URL url(String url) throws Exception {
        return new URI(url).toURL();
    }

    private SiteMap parse(SiteMapParser parser, String contentType, byte[] content, String url) throws Exception {
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url(url));
        assertFalse(asm.isIndex());
        assertTrue(asm.isProcessed());
        return (SiteMap) asm;
    }

    @Test
    public void testDefaultLimits() {
        SiteMapParser parser = new SiteMapParser();
        assertEquals(50000, parser.getMaxUrls());
        assertEquals(52428800L, parser.getMaxBytes());
        assertEquals(2048, parser.getMaxUrlLength());
    }

    @Test
    public void testInvalidLimits() {
        SiteMapParser parser = new SiteMapParser();
        assertThrows(IllegalArgumentException.class, () -> parser.setMaxUrls(0));
        assertThrows(IllegalArgumentException.class, () -> parser.setMaxBytes(-1));
        assertThrows(IllegalArgumentException.class, () -> parser.setMaxUrlLength(0));
    }

    @Test
    public void testXmlSitemapDefaultMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        // a sitemap with exactly the max. number of URLs is not truncated
        SiteMap sm = parse(parser, "text/xml", getXmlSitemap(SiteMapParser.MAX_URLS), "http://www.example.com/sitemap.xml");
        assertEquals(SiteMapParser.MAX_URLS, sm.getSiteMapUrls().size());

        sm = parse(parser, "text/xml", getXmlSitemap(SiteMapParser.MAX_URLS + 1), "http://www.example.com/sitemap.xml");
        assertEquals(SiteMapParser.MAX_URLS, sm.getSiteMapUrls().size());
    }

    @Test
    public void testXmlSitemapMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        SiteMap sm = parse(parser, "text/xml", getXmlSitemap(10), "http://www.example.com/sitemap.xml");
        assertEquals(10, sm.getSiteMapUrls().size());

        sm = parse(parser, "text/xml", getXmlSitemap(25), "http://www.example.com/sitemap.xml");
        assertEquals(10, sm.getSiteMapUrls().size());
        assertEquals("http://www.example.com/page9.html", sm.getSiteMapUrls().toArray(new SiteMapURL[0])[9].getUrl().toString());
    }

    @Test
    public void testXmlSitemapMaxUrlsSkippedNotCounted() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        // skip every second URL
        parser.setURLFilter((String u) -> u.matches(".*[02468]\\.html") ? u : null);
        SiteMap sm = parse(parser, "text/xml", getXmlSitemap(20), "http://www.example.com/sitemap.xml");
        assertEquals(10, sm.getSiteMapUrls().size());
    }

    @Test
    public void testGzippedXmlSitemapMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        SiteMap sm = parse(parser, "application/gzip", gzip(getXmlSitemap(25)), "http://www.example.com/sitemap.xml.gz");
        assertEquals(10, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapIndexMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        AbstractSiteMap asm = parser.parseSiteMap("text/xml", getXmlSitemapIndex(25), url("http://www.example.com/sitemapindex.xml"));
        assertTrue(asm.isIndex());
        assertTrue(asm.isProcessed());
        assertEquals(10, ((SiteMapIndex) asm).getSitemaps().size());
    }

    @Test
    public void testRssMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        SiteMap sm = parse(parser, "application/rss+xml", getRssFeed(25), "http://www.example.com/feed.rss");
        assertEquals(10, sm.getSiteMapUrls().size());
    }

    @Test
    public void testAtomMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        SiteMap sm = parse(parser, "application/atom+xml", getAtomFeed(25), "http://www.example.com/feed.atom");
        assertEquals(10, sm.getSiteMapUrls().size());
    }

    @Test
    public void testTextSitemapMaxUrls() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        SiteMap sm = parse(parser, "text/plain", getTextSitemap(10), "http://www.example.com/sitemap.txt");
        assertEquals(10, sm.getSiteMapUrls().size());

        sm = parse(parser, "text/plain", getTextSitemap(25), "http://www.example.com/sitemap.txt");
        assertEquals(10, sm.getSiteMapUrls().size());

        sm = parse(parser, "application/gzip", gzip(getTextSitemap(25)), "http://www.example.com/sitemap.txt.gz");
        assertEquals(10, sm.getSiteMapUrls().size());
    }

    @Test
    public void testMaxBytesNotExceeded() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        byte[] xml = getXmlSitemap(100);
        byte[] text = getTextSitemap(100);

        // content with a size equal to the limit is accepted
        parser.setMaxBytes(xml.length);
        assertEquals(100, parse(parser, "text/xml", xml, "http://www.example.com/sitemap.xml").getSiteMapUrls().size());
        assertEquals(100, parse(parser, "application/gzip", gzip(xml), "http://www.example.com/sitemap.xml.gz").getSiteMapUrls().size());

        parser.setMaxBytes(text.length);
        assertEquals(100, parse(parser, "text/plain", text, "http://www.example.com/sitemap.txt").getSiteMapUrls().size());
        assertEquals(100, parse(parser, "application/gzip", gzip(text), "http://www.example.com/sitemap.txt.gz").getSiteMapUrls().size());
    }

    @Test
    public void testMaxBytesExceeded() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        byte[] xml = getXmlSitemap(100);
        byte[] text = getTextSitemap(100);

        parser.setMaxBytes(xml.length - 1);
        assertSizeLimitExceeded(parser, "text/xml", xml, "http://www.example.com/sitemap.xml");
        assertSizeLimitExceeded(parser, "application/gzip", gzip(xml), "http://www.example.com/sitemap.xml.gz");

        parser.setMaxBytes(text.length - 1);
        assertSizeLimitExceeded(parser, "text/plain", text, "http://www.example.com/sitemap.txt");
        assertSizeLimitExceeded(parser, "application/gzip", gzip(text), "http://www.example.com/sitemap.txt.gz");
    }

    @Test
    public void testMaxBytesExceededGzipHighlyCompressed() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxBytes(1024 * 1024);
        // long runs of white space: small if compressed, large if uncompressed
        byte[] xml = generate(XML_DECLARATION + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n", //
                        " <url><loc>http://www.example.com/page%d.html</loc></url>" + " ".repeat(1024) + "\n", "</urlset>", 2048);
        byte[] content = gzip(xml);
        assertTrue(content.length < parser.getMaxBytes());
        assertSizeLimitExceeded(parser, "application/gzip", content, "http://www.example.com/sitemap.xml.gz");
    }

    @Test
    public void testMaxBytesExceededPartialAllowed() throws Exception {
        SiteMapParser parser = new SiteMapParser(true, true);
        byte[] xml = getXmlSitemap(100);
        byte[] text = getTextSitemap(100);

        parser.setMaxBytes(xml.length / 2);
        int n = parse(parser, "text/xml", xml, "http://www.example.com/sitemap.xml").getSiteMapUrls().size();
        assertTrue(n > 0 && n < 100, "Expected truncated sitemap but got " + n + " URLs");
        n = parse(parser, "application/gzip", gzip(xml), "http://www.example.com/sitemap.xml.gz").getSiteMapUrls().size();
        assertTrue(n > 0 && n < 100, "Expected truncated sitemap but got " + n + " URLs");

        parser.setMaxBytes(text.length / 2);
        n = parse(parser, "text/plain", text, "http://www.example.com/sitemap.txt").getSiteMapUrls().size();
        assertTrue(n > 0 && n < 100, "Expected truncated sitemap but got " + n + " URLs");
        n = parse(parser, "application/gzip", gzip(text), "http://www.example.com/sitemap.txt.gz").getSiteMapUrls().size();
        assertTrue(n > 0 && n < 100, "Expected truncated sitemap but got " + n + " URLs");
    }

    @Test
    public void testFeedMaxUrlsStrictNamespace() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setStrictNamespace(true);
        parser.setMaxUrls(10);
        assertEquals(10, parse(parser, "application/rss+xml", getRssFeed(25), "http://www.example.com/feed.rss").getSiteMapUrls().size());
        assertEquals(10, parse(parser, "application/atom+xml", getAtomFeed(25), "http://www.example.com/feed.atom").getSiteMapUrls().size());
    }

    @Test
    public void testRssFilteredUrlsNotCounted() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(10);
        // skip every second URL
        parser.setURLFilter((String u) -> u.matches(".*[02468]\\.html") ? u : null);
        SiteMap sm = parse(parser, "application/rss+xml", getRssFeed(25), "http://www.example.com/feed.rss");
        assertEquals(10, sm.getSiteMapUrls().size());
        for (SiteMapURL u : sm.getSiteMapUrls()) {
            assertTrue(u.getUrl().toString().matches(".*[02468]\\.html"), "Filtered URL added: " + u.getUrl());
        }
    }

    @Test
    public void testTextSitemapTruncatedLastLineSkipped() throws Exception {
        SiteMapParser parser = new SiteMapParser(true, true);
        byte[] text = getTextSitemap(100);
        // cut in the middle of a URL
        parser.setMaxBytes(text.length / 2 + 25);
        for (SiteMap sm : new SiteMap[] { parse(parser, "text/plain", text, "http://www.example.com/sitemap.txt"),
                        parse(parser, "application/gzip", gzip(text), "http://www.example.com/sitemap.txt.gz") }) {
            assertTrue(sm.getSiteMapUrls().size() < 100);
            for (SiteMapURL u : sm.getSiteMapUrls()) {
                assertTrue(u.getUrl().toString().endsWith(".html"), "Incomplete URL added: " + u.getUrl());
            }
        }
    }

    @Test
    public void testMaxUrlsBrokenSitemapIndex() throws Exception {
        // a broken sitemap index with more entries than allowed
        byte[] content = (XML_DECLARATION + "<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" //
                        + " <sitemap><loc>http://www.example.com/sitemap1.xml</loc></sitemap>\n" //
                        + " <sitemap><loc>http://www.example.com/sitemap2.xml</loc></sitemap>\n" //
                        + " <sitemap><loc>http://www.example.com/sitemap3.xml</loc><broken").getBytes(UTF_8);
        URL url = url("http://www.example.com/sitemapindex.xml");

        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrls(2);
        assertThrows(UnknownFormatException.class, () -> parser.parseSiteMap("text/xml", content, url));

        SiteMapParser partialParser = new SiteMapParser(true, true);
        partialParser.setMaxUrls(2);
        AbstractSiteMap asm = partialParser.parseSiteMap("text/xml", content, url);
        assertTrue(asm.isIndex());
        assertEquals(2, ((SiteMapIndex) asm).getSitemaps().size());
    }

    /** URL with the given length in characters */
    private static String urlOfLength(int length) {
        String prefix = "http://www.example.com/";
        return prefix + "a".repeat(length - prefix.length());
    }

    /**
     * Assert that the sitemap holds only the first URL, and the second one is
     * skipped
     */
    private static void assertOnlyUrl(String expected, SiteMap sm) {
        assertEquals(1, sm.getSiteMapUrls().size(), "Overlong URL not skipped in " + sm.getType() + " sitemap");
        assertEquals(expected, sm.getSiteMapUrls().iterator().next().getUrl().toString());
    }

    @Test
    public void testMaxUrlLength() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        String max = urlOfLength(SiteMapParser.MAX_URL_LENGTH);
        String tooLong = urlOfLength(SiteMapParser.MAX_URL_LENGTH + 1);

        byte[] xml = (XML_DECLARATION + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" //
                        + " <url><loc>" + max + "</loc></url>\n" //
                        + " <url><loc>" + tooLong + "</loc></url>\n" //
        + "</urlset>").getBytes(UTF_8);
        assertOnlyUrl(max, parse(parser, "text/xml", xml, "http://www.example.com/sitemap.xml"));
        assertOnlyUrl(max, parse(parser, "application/gzip", gzip(xml), "http://www.example.com/sitemap.xml.gz"));

        byte[] rss = (XML_DECLARATION + "<rss version=\"2.0\">\n<channel>\n<title>Test</title>\n<link>http://www.example.com/</link>\n" //
                        + " <item><link>" + max + "</link></item>\n" //
                        + " <item><link>" + tooLong + "</link></item>\n" //
        + "</channel>\n</rss>").getBytes(UTF_8);
        assertOnlyUrl(max, parse(parser, "application/rss+xml", rss, "http://www.example.com/feed.rss"));

        byte[] atom = (XML_DECLARATION + "<feed xmlns=\"http://www.w3.org/2005/Atom\">\n<title>Test</title>\n" //
                        + " <entry><link href=\"" + max + "\"/></entry>\n" //
                        + " <entry><link href=\"" + tooLong + "\"/></entry>\n" //
        + "</feed>").getBytes(UTF_8);
        assertOnlyUrl(max, parse(parser, "application/atom+xml", atom, "http://www.example.com/feed.atom"));

        byte[] text = (max + "\n" + tooLong + "\n").getBytes(UTF_8);
        assertOnlyUrl(max, parse(parser, "text/plain", text, "http://www.example.com/sitemap.txt"));

        byte[] index = (XML_DECLARATION + "<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" //
                        + " <sitemap><loc>" + max + "</loc></sitemap>\n" //
                        + " <sitemap><loc>" + tooLong + "</loc></sitemap>\n" //
        + "</sitemapindex>").getBytes(UTF_8);
        AbstractSiteMap asm = parser.parseSiteMap("text/xml", index, url("http://www.example.com/sitemapindex.xml"));
        assertTrue(asm.isIndex());
        assertEquals(1, ((SiteMapIndex) asm).getSitemaps().size());
        assertEquals(max, ((SiteMapIndex) asm).getSitemaps().iterator().next().getUrl().toString());
    }

    @Test
    public void testMaxUrlLengthSkippedDataNotPassedOn() throws Exception {
        // the data of a skipped URL must not be attached to the next URL
        SiteMapParser parser = new SiteMapParser();
        parser.enableExtensions();
        String tooLong = urlOfLength(SiteMapParser.MAX_URL_LENGTH + 1);
        byte[] xml = (XML_DECLARATION + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"" //
                        + " xmlns:image=\"http://www.google.com/schemas/sitemap-image/1.1\">\n" //
                        + " <url><loc>" + tooLong + "</loc><lastmod>2026-12-02</lastmod><changefreq>daily</changefreq><priority>0.9</priority>" //
                        + "<image:image><image:loc>http://www.example.com/long.png</image:loc></image:image></url>\n" //
                        + " <url><loc>http://www.example.com/2</loc></url>\n" //
                        + "</urlset>").getBytes(UTF_8);
        SiteMap sm = parse(parser, "text/xml", xml, "http://www.example.com/sitemap.xml");
        assertEquals(1, sm.getSiteMapUrls().size());
        SiteMapURL u = sm.getSiteMapUrls().iterator().next();
        assertEquals("http://www.example.com/2", u.getUrl().toString());
        assertNull(u.getLastModified());
        assertNull(u.getChangeFrequency());
        assertEquals(SiteMapURL.DEFAULT_PRIORITY, u.getPriority());
        ExtensionMetadata[] images = u.getAttributesForExtension(Extension.IMAGE);
        assertTrue(images == null || images.length == 0, "Image of skipped URL attached");

        byte[] index = (XML_DECLARATION + "<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" //
                        + " <sitemap><loc>" + tooLong + "</loc><lastmod>2026-12-02</lastmod></sitemap>\n" //
                        + " <sitemap><loc>http://www.example.com/sitemap2.xml</loc></sitemap>\n" //
                        + "</sitemapindex>").getBytes(UTF_8);
        SiteMapIndex smi = (SiteMapIndex) parser.parseSiteMap("text/xml", index, url("http://www.example.com/sitemapindex.xml"));
        assertEquals(1, smi.getSitemaps().size());
        AbstractSiteMap s = smi.getSitemaps().iterator().next();
        assertEquals("http://www.example.com/sitemap2.xml", s.getUrl().toString());
        assertNull(s.getLastModified());
    }

    @Test
    public void testMaxUrlLengthSurroundingWhiteSpace() throws Exception {
        // white space around the URL is not counted
        SiteMapParser parser = new SiteMapParser();
        String max = urlOfLength(SiteMapParser.MAX_URL_LENGTH);
        byte[] xml = (XML_DECLARATION + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n" //
                        + " <url><loc>\n    " + max + "\n  </loc></url>\n" //
        + "</urlset>").getBytes(UTF_8);
        assertEquals(1, parse(parser, "text/xml", xml, "http://www.example.com/sitemap.xml").getSiteMapUrls().size());
    }

    @Test
    public void testMaxUrlLengthConfigured() throws Exception {
        SiteMapParser parser = new SiteMapParser();
        parser.setMaxUrlLength(100);
        byte[] text = (urlOfLength(100) + "\n" + urlOfLength(101) + "\n").getBytes(UTF_8);
        assertOnlyUrl(urlOfLength(100), parse(parser, "text/plain", text, "http://www.example.com/sitemap.txt"));

        // overlong URLs are not passed to the URL filter
        parser.setURLFilter((String u) -> {
            assertTrue(u.length() <= 100, "Overlong URL passed to filter");
            return u;
        });
        assertOnlyUrl(urlOfLength(100), parse(parser, "text/plain", text, "http://www.example.com/sitemap.txt"));
    }

    private void assertSizeLimitExceeded(SiteMapParser parser, String contentType, byte[] content, String url) {
        UnknownFormatException e = assertThrows(UnknownFormatException.class, () -> parser.parseSiteMap(contentType, content, url(url)));
        assertTrue(e.getMessage().contains("exceeds the size limit"), "Unexpected message: " + e.getMessage());
    }
}
