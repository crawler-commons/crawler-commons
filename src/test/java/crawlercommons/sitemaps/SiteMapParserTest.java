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

import crawlercommons.filters.basic.BasicURLNormalizer;
import crawlercommons.sitemaps.AbstractSiteMap.SitemapType;

import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

public class SiteMapParserTest {

    @BeforeEach
    public void setUp() throws Exception {
    }

    @AfterEach
    public void tearDown() throws Exception {
    }

    @Test
    public void testSitemapIndex() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") //
                        .append("<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n") //
                        .append(" <sitemap>\n") //
                        .append("  <loc>http://www.example.com/sitemap1.xml.gz</loc>\n") //
                        .append("  <lastmod><![CDATA[2004-10-01T18:23:17+00:00]]></lastmod>\n") //
                        .append(" </sitemap>\n") //
                        .append("<sitemap>\n") //
                        .append("  <loc>http://www.example.com/sitemap2.xml.gz</loc>\n") //
                        .append("  <lastmod>2005-01-01</lastmod>\n") //
                        .append(" </sitemap>\n") //
                        .append("<sitemap>\n") //
                        .append("  <loc>http://www.example.com/dynsitemap?date=now&amp;all=true</loc>\n") //
                        .append("  <lastmod>2004-10-01T18:23:17&#43;00:00</lastmod>\n") //
                        .append(" </sitemap>\n") //
                        .append("<sitemap>\n") //
                        .append("  <loc>http://www.example.com/dynsitemap<![CDATA[?date=lastyear&all=false]]></loc>\n") //
                        .append(" </sitemap>\n") //
                        .append("</sitemapindex>");
        byte[] content = scontent.toString().getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemapindex.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        AbstractSiteMapTest.testSerializable(asm);
        assertEquals(true, asm.isIndex());
        assertEquals(true, asm instanceof SiteMapIndex);

        SiteMapIndex smi = (SiteMapIndex) asm;
        assertEquals(4, smi.getSitemaps().size());

        AbstractSiteMap currentSiteMap = smi.getSitemap(new URI("http://www.example.com/sitemap1.xml.gz").toURL());
        assertNotNull(currentSiteMap);
        assertEquals("http://www.example.com/sitemap1.xml.gz", currentSiteMap.getUrl().toString());
        assertEquals(SiteMap.convertToDate("2004-10-01T18:23:17+00:00"), currentSiteMap.getLastModified());

        assertTrue(currentSiteMap.toString().contains("T18:23"));

        currentSiteMap = smi.getSitemap(new URI("http://www.example.com/sitemap2.xml.gz").toURL());
        assertNotNull(currentSiteMap);
        assertEquals("http://www.example.com/sitemap2.xml.gz", currentSiteMap.getUrl().toString());
        assertEquals(SiteMap.convertToDate("2005-01-01"), currentSiteMap.getLastModified());

        currentSiteMap = smi.getSitemap(new URI("http://www.example.com/dynsitemap?date=now&all=true").toURL());
        assertNotNull(currentSiteMap, "<loc> with entities not found");
        assertEquals("http://www.example.com/dynsitemap?date=now&all=true", currentSiteMap.getUrl().toString());
        // test <lastmodified> containing a character entity - the input is
        // passed in chunks to the characters(...) method in the XMLIndexHandler
        assertNotNull(currentSiteMap.getLastModified(), "<lastmod> containing entities");
        assertEquals(SiteMap.convertToDate("2004-10-01T18:23:17+00:00"), currentSiteMap.getLastModified(), "<lastmod> containing entities");

        currentSiteMap = smi.getSitemap(new URI("http://www.example.com/dynsitemap?date=lastyear&all=false").toURL());
        assertNotNull(currentSiteMap, "<loc> with CDATA not found");
        assertEquals("http://www.example.com/dynsitemap?date=lastyear&all=false", currentSiteMap.getUrl().toString());
    }

    @Test
    public void testSitemapXXE() throws IOException, URISyntaxException {
        // A file on disk that would be read if we were vulnerable to XXE
        File doNotVisit = new File("src/test/resources/sitemaps/do-not-visit.txt");

        // Create a sitemap with an external entity referring to the local file
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") //
                        .append("<!DOCTYPE urlset [\n") //
                        .append("  <!ENTITY test SYSTEM \"file://" + doNotVisit.getAbsolutePath() + "\">\n") //
                        .append("]>\n") //
                        .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n") //
                        .append("  <url>\n") //
                        .append("    <loc>http://www.example.com/visit-here</loc>\n") //
                        .append("    <lastmod>2019-06-19</lastmod>\n") //
                        .append("   </url>\n") //
                        .append("  <url>\n") //
                        .append("    <loc>&test;</loc>\n") //
                        .append("    <lastmod>2019-06-19</lastmod>\n") //
                        .append("  </url>\n") //
                        .append("</urlset>");
        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/sitemap.xxe.xml").toURL();
        Assertions.assertThrows(UnknownFormatException.class,
            () -> parser.parseSiteMap(contentType, content, url));
    }

    @Test
    public void testSitemapXXEWithDocTypeAllowed() throws UnknownFormatException, IOException, URISyntaxException {
        // A file on disk that would be read if we were vulnerable to XXE
        File doNotVisit = new File("src/test/resources/sitemaps/do-not-visit.txt");

        // Create a sitemap with an external entity referring to the local file
        SiteMapParser parser = new SiteMapParser();
        parser.setAllowDocTypeDefinitions(true);
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") //
                        .append("<!DOCTYPE urlset [\n") //
                        .append("  <!ENTITY test SYSTEM \"file://" + doNotVisit.getAbsolutePath() + "\">\n") //
                        .append("]>\n") //
                        .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n") //
                        .append("  <url>\n") //
                        .append("    <loc>http://www.example.com/visit-here</loc>\n") //
                        .append("    <lastmod>2019-06-19</lastmod>\n") //
                        .append("   </url>\n") //
                        .append("  <url>\n") //
                        .append("    <loc>&test;</loc>\n") //
                        .append("    <lastmod>2019-06-19</lastmod>\n") //
                        .append("  </url>\n") //
                        .append("</urlset>");
        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/sitemap.xxe.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(SitemapType.XML, asm.getType());
        assertEquals(true, asm instanceof SiteMap);
        assertEquals(true, asm.isProcessed());
        SiteMap sm = (SiteMap) asm;

        // Should only return a single valid URL and ignore the external entity
        assertEquals(1, sm.getSiteMapUrls().size());
        assertEquals(new URI("http://www.example.com/visit-here").toURL(), sm.getSiteMapUrls().iterator().next().getUrl());
    }

    @Test
    public void testSitemapXIncludeDisabled() throws UnknownFormatException, IOException, URISyntaxException {
        // A file on disk that would be read if we were vulnerable to XInclude
        // attacks
        File doNotVisit = new File("src/test/resources/sitemaps/do-not-visit.txt");

        // Create a sitemap containing a XInclude referring to the local file
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") //
                        .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\"\n") //
                        .append("        xmlns:xi=\"http://www.w3.org/2001/XInclude\">") //
                        .append("  <url>\n") //
                        .append("    <loc>http://www.example.com/visit-here</loc>\n") //
                        .append("    <lastmod>2019-06-19</lastmod>\n") //
                        .append("   </url>\n") //
                        .append("  <url>\n") //
                        .append("    <loc><xi:include href=\"file://" + doNotVisit.getAbsolutePath() + "\" parse=\"text\"/></loc>\n") //
                        .append("    <lastmod>2019-06-19</lastmod>\n") //
                        .append("  </url>\n") //
                        .append("</urlset>");
        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/sitemap.xinclude.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(SitemapType.XML, asm.getType());
        assertEquals(true, asm instanceof SiteMap);
        assertEquals(true, asm.isProcessed());
        SiteMap sm = (SiteMap) asm;

        // Should only return a single valid URL and ignore the URL contained in
        // the external entity
        assertEquals(1, sm.getSiteMapUrls().size());
        assertEquals(new URI("http://www.example.com/visit-here").toURL(), sm.getSiteMapUrls().iterator().next().getUrl());
    }

    @Test
    public void testSitemapWithNamespace() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        parser.setStrictNamespace(true);
        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/sitemap.ns.xml");

        URL url = new URI("http://www.example.com/sitemap.ns.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(content, url);
        assertEquals(SitemapType.XML, asm.getType());
        assertEquals(true, asm instanceof SiteMap);
        assertEquals(true, asm.isProcessed());
        SiteMap sm = (SiteMap) asm;

        assertEquals(2, sm.getSiteMapUrls().size());
        assertEquals(SiteMapURL.ChangeFrequency.DAILY, sm.getSiteMapUrls().iterator().next().getChangeFrequency());
    }

    @Test
    public void testSitemapWithWrongNamespace() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        parser.setStrictNamespace(true);

        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/sitemap.badns.xml");

        URL url = new URI("http://www.example.com/sitemap.badns.xml").toURL();
        AbstractSiteMap asm;
        try {
            asm = parser.parseSiteMap(content, url);
            fail("Expected an UnknownFormatException because of wrong namespace");
        } catch (UnknownFormatException e) {
            assertTrue(e.getMessage().matches("Namespace .* not accepted"));
        }

        // try again in lenient mode
        parser.setStrictNamespace(false);
        asm = parser.parseSiteMap(content, url);
        assertEquals(SitemapType.XML, asm.getType());
        assertEquals(true, asm instanceof SiteMap);
        assertEquals(true, asm.isProcessed());
        SiteMap sm = (SiteMap) asm;

        assertEquals(2, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapTXT() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/plain";
        String scontent = "http://www.example.com/catalog?item=1\nhttp://www.example.com/catalog?item=11";
        byte[] content = scontent.getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemap.txt").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        AbstractSiteMapTest.testSerializable(asm);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(2, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapTXTWithXMLExt() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String scontent = "http://www.example.com/catalog?item=1\nhttp://www.example.com/catalog?item=11";
        byte[] content = scontent.getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemap.xml").toURL();
        String contentType = "text/plain";

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(2, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapTXTWithWrongMimeType() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String scontent = "http://www.example.com/catalog?item=1\nhttp://www.example.com/catalog?item=11";
        byte[] content = scontent.getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemap.xml").toURL();
        String contentType = "application/bogus";

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(2, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapTXTfilterUrls() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        parser.setURLFilter(new BasicURLNormalizer());
        String contentType = "text/plain";
        String scontent = "www.example.com/catalog?item=1\nhttp://www.example.com/catalog?item=11#anchor";
        byte[] content = scontent.getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemap.txt").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        AbstractSiteMapTest.testSerializable(asm);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(2, sm.getSiteMapUrls().size());
        String[] normUrls = { "http://www.example.com/catalog?item=1", "http://www.example.com/catalog?item=11" };
        List<String> urls = sm.getSiteMapUrls().stream().map(u -> u.getUrl().toString()).collect(Collectors.toList());
        assertTrue(urls.containsAll(Arrays.asList(normUrls)));
    }

    @Test
    public void testSitemapXML() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        byte[] content = getXMLSitemapAsBytes();
        URL url = new URI("http://www.example.com/sitemap.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        AbstractSiteMapTest.testSerializable(asm);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(5, sm.getSiteMapUrls().size());

        SiteMapURL[] found = sm.getSiteMapUrls().toArray(new SiteMapURL[5]);
        for (int i = 0; i < found.length; i++) {
            validateSiteMapUrl(i, found[i]);
        }
    }

    @Test
    public void testSitemapXMLleadingWhiteSpace() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder();
        scontent.append("\ufeff"); // leading BOM
        scontent.append("\n \t\r\n"); // and leading white space
        byte[] content = getXMLSitemapAsBytes(scontent);
        URL url = new URI("http://www.example.com/sitemap.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);
    }

    @Test
    public void testSitemapXMLMediaTypes() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        byte[] content = getXMLSitemapAsBytes();
        URL url = new URI("http://www.example.com/sitemap.nonXmlExt").toURL();

        final String[] XML_CONTENT_TYPES = new String[] { "text/xml", "application/x-xml", "application/xml", "application/atom+xml", "application/rss+xml" };
        for (String contentType : XML_CONTENT_TYPES) {
            AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
            assertEquals(false, asm.isIndex());
            assertEquals(true, asm instanceof SiteMap);
            SiteMap sm = (SiteMap) asm;
            assertEquals(5, sm.getSiteMapUrls().size());
            SiteMapURL[] found = sm.getSiteMapUrls().toArray(new SiteMapURL[5]);
            for (int i = 0; i < found.length; i++) {
                validateSiteMapUrl(i, found[i]);
            }
        }
    }

    @Test
    public void testSitemapXMLfilterUrls() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        parser.setURLFilter(new BasicURLNormalizer());
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        getXMLSitemapAsBytes(scontent);

        // remove "http://" for first URL
        int pos = scontent.indexOf(SITEMAP_URLS[0][0]);
        scontent.replace(pos, pos + 7, "");

        // append "#anchor" to second URL
        pos = scontent.indexOf(SITEMAP_URLS[1][0]) + SITEMAP_URLS[1][0].length();
        scontent.replace(pos, pos, "#anchor");

        byte[] content = scontent.toString().getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemap.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        AbstractSiteMapTest.testSerializable(asm);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(5, sm.getSiteMapUrls().size());

        SiteMapURL[] found = sm.getSiteMapUrls().toArray(new SiteMapURL[5]);
        for (int i = 0; i < found.length; i++) {
            validateSiteMapUrl(i, found[i]);
        }
    }

    /** This Sitemap contains badly formatted XML and can't be read */
    @Test
    public void testSitemapParserBrokenXml() {
        Assertions.assertThrows(UnknownFormatException.class, () -> {
            SiteMapParser parser = new SiteMapParser();
            String contentType = "text/xml";
            StringBuilder scontent = new StringBuilder(1024);
            scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>").append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">")
                            .append("<url><!-- This file is not a valid XML file --></url>").append("<url><loc> http://cs.harding.edu/fmccown/sitemaps/something.html</loc>")
                            .append("</url><!-- missing opening url tag --></url></urlset>");
            byte[] content = scontent.toString().getBytes(UTF_8);
            URL url = new URI("http://www.example.com/sitemapindex.xml").toURL();

            // This Sitemap contains badly formatted XML and can't be read
            parser.parseSiteMap(contentType, content, url);
        });
    }

    @Test
    public void testMissingLocSitemapIndexFile() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/sitemap.index.xml");

        URL url = new URI("http://www.example.com/sitemap.index.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(content, url);
        assertEquals(true, asm.isIndex());
        assertEquals(true, asm instanceof SiteMapIndex);
        SiteMapIndex sm = (SiteMapIndex) asm;
        assertEquals(15, sm.getSitemaps().size());
        String sitemap = "https://example.com/sitemap.jss?portalCode=10260&lang=en";
        try {
            assertNotNull(sm.getSitemap(new URI(sitemap).toURL()), "Sitemap " + sitemap + " not found in sitemap index");
        } catch (MalformedURLException | URISyntaxException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    @Test
    public void testUnclosedSitemapIndexFile() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        StringBuilder scontent = new StringBuilder();
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>") //
                        .append("<sitemapindex>") //
                        .append(" <sitemap>") //
                        .append("  <loc>https://www.example.org/sitemap1.xml</loc>") //
                        .append("  <loc>https://www.example.org/sitemap2.xml</loc>") //
                        .append(" </sitemap>") //
                        .append("</sitemapindex>");
        byte[] content = scontent.toString().getBytes(UTF_8);
        URL url = new URI("http://www.example.com/sitemapindex.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(content, url);
        assertEquals(true, asm.isIndex());
        assertEquals(true, asm instanceof SiteMapIndex);
        SiteMapIndex sm = (SiteMapIndex) asm;
        assertEquals(2, sm.getSitemaps().size());
        String urlSecondSitemap = "https://www.example.org/sitemap2.xml";
        AbstractSiteMap secondSitemap = sm.getSitemap(new URI(urlSecondSitemap).toURL());
        assertNotNull(secondSitemap, "Sitemap " + urlSecondSitemap + " not found in sitemap index");

        // check reset of attributes (lastmod) when "autoclosing" <sitemap>
        // elements
        scontent = new StringBuilder();
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") //
                        .append("<sitemapindex>\n") //
                        .append(" <sitemap>\n") //
                        .append("  <loc>https://www.example.org/sitemap1.xml</loc>\n") //
                        .append("  <lastmod>2004-10-01T18:23:17+00:00</lastmod>\n") //
                        .append("  <loc>https://www.example.org/sitemap2.xml</loc>\n") //
                        .append("  <loc>https://www.example.org/sitemap3.xml</loc>\n") //
                        .append("  <lastmod>2005-11-02T19:24:18+00:00</lastmod>\n") //
                        .append(" </sitemap>\n") //
                        .append("</sitemapindex>");
        content = scontent.toString().getBytes(UTF_8);
        asm = parser.parseSiteMap(content, url);
        assertEquals(true, asm.isIndex());
        assertEquals(true, asm instanceof SiteMapIndex);
        sm = (SiteMapIndex) asm;
        assertEquals(3, sm.getSitemaps().size());
        secondSitemap = sm.getSitemap(new URI(urlSecondSitemap).toURL());
        assertNotNull(secondSitemap, "Sitemap " + urlSecondSitemap + " not found in sitemap index");
        assertNull(secondSitemap.getLastModified(), "Sitemap " + urlSecondSitemap + " without modification date");
    }

    @Test
    public void testStripUnicodeWhiteSpace() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        StringBuilder scontent = new StringBuilder();
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n") //
                        .append("<sitemapindex>\n") //
                        .append(" <sitemap>\n") //
                        .append("  <loc>\n") //
                        .append("   <![CDATA[ https://www.example.com/sitemap1.xml ]]>\n") //
                        .append("  </loc>\n") //
                        .append(" </sitemap>\n") //
                        .append(" <sitemap>\n") //
                        .append("  <loc>\n") //
                        .append("   <![CDATA[\u00a0https://www.example.com/sitemap2.xml ]]> \u2000\n") //
                        .append("  </loc>\n") //
                        .append(" </sitemap>\n") //
                        .append("</sitemapindex>");
        byte[] content = scontent.toString().getBytes(UTF_8);
        URL url = new URI("https://www.example.com/sitemapindex.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(content, url);
        assertEquals(true, asm.isIndex());
        assertEquals(true, asm instanceof SiteMapIndex);
        SiteMapIndex sm = (SiteMapIndex) asm;
        assertEquals(2, sm.getSitemaps().size());
        String sitemap = "https://www.example.com/sitemap2.xml";
        assertNotNull(sm.getSitemap(new URI(sitemap).toURL()), "Sitemap " + sitemap + " not found in sitemap index");
    }

    @Test
    public void testSitemapGZ() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "application/gzip";
        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/xmlSitemap.gz");

        URL url = new URI("http://www.example.com/sitemap.xml.gz").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);
        SiteMap sm = (SiteMap) asm;
        assertEquals(5, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapTextGZ() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "application/gzip";
        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/sitemap.txt.gz");

        URL url = new URI("http://www.example.com/sitemap.txt.gz").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);
        SiteMap sm = (SiteMap) asm;
        assertEquals(5, sm.getSiteMapUrls().size());
    }

    @Test
    public void testSitemapGZMediaTypes() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/xmlSitemap.gz");

        final String[] GZ_CONTENT_TYPES = new String[] { "application/gzip", "application/x-gzip", "application/x-gunzip", "application/gzipped", "application/gzip-compressed", "gzip/document" };
        for (String contentType : GZ_CONTENT_TYPES) {
            URL url = new URI("http://www.example.com/sitemap").toURL();
            AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
            assertEquals(false, asm.isIndex());
            assertEquals(true, asm instanceof SiteMap);
            SiteMap sm = (SiteMap) asm;
            assertEquals(5, sm.getSiteMapUrls().size());
        }
    }

    @Test
    public void testSitemapWithInvalidContent() {
        Assertions.assertThrows(UnknownFormatException.class, () -> {
            SiteMapParser parser = new SiteMapParser();
            String contentType = "application/octet-stream";
            byte[] content = "this is a bogus sitemap".getBytes(StandardCharsets.UTF_8);
            URL url = new URI("http://www.example.com/sitemap").toURL();

            parser.parseSiteMap(contentType, content, url);
        });
    }

    @Test
    public void testLenientParser() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>").append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">").append("<url>")
                        .append("<loc>http://www.example.com/</loc>").append("</url>").append("</urlset>");
        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/subsection/sitemap.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(0, sm.getSiteMapUrls().size());

        // Now try again with lenient parsing. We should get one invalid URL
        parser = new SiteMapParser(false);
        asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        sm = (SiteMap) asm;
        assertEquals(1, sm.getSiteMapUrls().size());
        assertFalse(sm.getSiteMapUrls().iterator().next().isValid());
    }

    @Test
    public void testAtomFormat() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        byte[] content = getResourceAsBytes("src/test/resources/sitemaps/atom.xml");
        URL url = new URI("http://example.org/atom.xml").toURL();

        SiteMap sm = (SiteMap) parser.parseSiteMap(content, url);
        AbstractSiteMapTest.testSerializable(sm);

        assertEquals(1, sm.getSiteMapUrls().size());
        SiteMapURL smu = sm.getSiteMapUrls().iterator().next();
        assertEquals(new URI("http://example.org/2003/12/13/atom03").toURL(), smu.getUrl());
        // test for <updated>2003-12-13T18:30:02Z</updated>
        assertNotNull(smu.getLastModified());
        assertEquals(12, ZonedDateTime.ofInstant(smu.getLastModified().toInstant(), AbstractSiteMap.TIME_ZONE_UTC).get(ChronoField.MONTH_OF_YEAR));
    }

    @Test
    public void testRSSFormat() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser(true, false);
        byte[] content = getResourceAsBytes("src/test/resources/rss/feed.rss");
        URL url = new URI("https://www.example.com/index.php?feed/rss").toURL();

        SiteMap sm = (SiteMap) parser.parseSiteMap(content, url);
        AbstractSiteMapTest.testSerializable(sm);

        assertEquals(4, sm.getSiteMapUrls().size());
        Iterator<SiteMapURL> it = sm.getSiteMapUrls().iterator();
        SiteMapURL smu = it.next();
        assertEquals(new URI("https://www.example.com/blog/post/1").toURL(), smu.getUrl());
        // test for <pubDate>Sun, 06 Sep 2009 16:20:00 +0000</pubDate>
        assertNotNull(smu.getLastModified());
        assertEquals(9, ZonedDateTime.ofInstant(smu.getLastModified().toInstant(), AbstractSiteMap.TIME_ZONE_UTC).get(ChronoField.MONTH_OF_YEAR));

        assertEquals(new URI("https://www.example.com/guid.html").toURL(), it.next().getUrl());
        assertEquals(new URI("https://www.example.com/foo?q=a&l=en").toURL(), it.next().getUrl());
        assertEquals(new URI("https://www.example.com/foo?q=a&l=fr").toURL(), it.next().getUrl());
    }

    /**
     * A &lt;guid isPermaLink="false"&gt; may not be assumed to be a URL. Do not
     * resolve it against the feed URL if it is not an absolute URL (e.g., a
     * number or a UUID).
     */
    @Test
    public void testRSSGuidNotPermaLink() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        URL url = new URI("http://www.example.com/rss.xml").toURL();
        String rss = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rss version=\"2.0\">\n<channel>\n<title>Main channel</title>\n" //
                        + "<item><title>News number 1</title><link>http://www.example.com/article_1</link><guid isPermaLink=\"false\">1001</guid></item>\n" //
                        + "<item><title>News number 2</title><guid isPermaLink=\"false\">1002</guid></item>\n" //
                        + "<item><title>News number 3</title><guid isPermaLink=\"False\">7bd204c6-1655-4c27-aeee-53f933c5395f</guid></item>\n" //
                        + "<item><title>News number 4</title><guid isPermaLink=\"false\">http://www.example.com/article_4</guid></item>\n" //
                        + "<item><title>News number 5</title><guid>/article_5</guid></item>\n" //
                        + "</channel>\n</rss>";
        Iterator<SiteMapURL> it = ((SiteMap) parser.parseSiteMap(contentType, rss.getBytes(UTF_8), url)).getSiteMapUrls().iterator();
        assertPubDate("Link", "article_1", null, it);
        assertPubDate("Absolute URL in a guid which is not a permalink", "article_4", null, it);
        assertPubDate("Relative permalink", "article_5", null, it);
        assertFalse(it.hasNext());
    }

    /**
     * Test processing RSS 1.0 sitemaps, which don't have an <rss> tag. E.g.
     * http://rss.slashdot.org/slashdot/slashdotMain?format=xml
     * 
     * See https://github.com/crawler-commons/crawler-commons/issues/87
     * 
     * @throws IOException
     * @throws UnknownFormatException
     * @throws URISyntaxException
     */
    @Test
    public void testRSS10SyndicationFormat() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();

        String contentType = "text/xml";
        URL url = new URI("http://www.example.com/sitemapindex.xml").toURL();
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\"?>")
                        .append("<rdf:RDF xmlns:rdf=\"http://www.w3.org/1999/02/22-rdf-syntax-ns#\"  xmlns=\"http://purl.org/rss/1.0/\">")
                        .append("<channel rdf:about=\"http://www.xml.com/xml/news.rss\">")
                        .append("<title>XML.com</title>")
                        .append("<link>http://www.example.com/pub</link>")
                        .append("<description>example.com</description>")
                        .append("<image rdf:resource=\"http://www.example.com/universal/images/xml_tiny.gif\" />")
                        .append("<items><rdf:Seq><rdf:li resource=\"http://www.example.com/pub/2000/08/09/xslt/xslt.html\" />")
                        .append("<rdf:li resource=\"http://www.example.com/pub/2000/08/09/rdfdb/index.html\" /></rdf:Seq></items></channel>")
                        .append("<image rdf:about=\"http://www.example.com/universal/images/xml_tiny.gif\"><title>XML.com</title><link>http://www.xml.com</link>")
                        .append("<url>http://www.example.com/universal/images/xml_tiny.gif</url></image>")
                        .append("<item rdf:about=\"http://www.example.com/pub/2000/08/09/xslt/xslt.html\"><title>Processing Inclusions with XSLT</title>")
                        .append("<link>http://www.example.com/pub/2000/08/09/xslt/xslt.html</link>")
                        .append("<description>Processing document inclusions with general XML tools can be problematic. This article proposes a way of preserving inclusion"
                                        + "information through SAX-based processing. </description> </item> </rdf:RDF>");
        byte[] content = scontent.toString().getBytes(UTF_8);
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(1, sm.getSiteMapUrls().size());
        assertEquals("http://www.example.com/pub/2000/08/09/xslt/xslt.html", sm.getSiteMapUrls().iterator().next().getUrl().toString());

        // Test RDF content type
        contentType = "application/rdf+xml";
        asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(1, ((SiteMap) asm).getSiteMapUrls().size());

        // Test without content type
        asm = parser.parseSiteMap(content, url);
        assertEquals(1, ((SiteMap) asm).getSiteMapUrls().size());
    }

    /**
     * Relative links in RSS items are resolved browser-style (pure query and
     * leading colon), see #636.
     */
    @Test
    public void testRSSRelativeLinks() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        URL url = new URI("http://www.example.com/news/feed.rss").toURL();
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>") //
                        .append("<rss version=\"2.0\"><channel><title>Example</title>") //
                        .append("<item><link>?page=2</link></item>") //
                        .append("<item><link>:colon</link></item>") //
                        .append("<item><link>article.html</link></item>") //
                        .append("</channel></rss>");
        byte[] content = scontent.toString().getBytes(UTF_8);
        AbstractSiteMap asm = parser.parseSiteMap("application/rss+xml", content, url);
        assertSame(SitemapType.RSS, asm.getType(), "Not an RSS");
        Iterator<SiteMapURL> it = ((SiteMap) asm).getSiteMapUrls().iterator();
        assertEquals("http://www.example.com/news/feed.rss?page=2", it.next().getUrl().toString());
        assertEquals("http://www.example.com/news/:colon", it.next().getUrl().toString());
        assertEquals("http://www.example.com/news/article.html", it.next().getUrl().toString());
        assertFalse(it.hasNext());
    }

    @Test
    public void testRSSPubDate() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        byte[] content = getResourceAsBytes("src/test/resources/rss/xmlRss_pubDate.xml");
        URL url = new URI("http://www.example.com/rss.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertSame(SitemapType.RSS, asm.getType(), "Not an RSS");
        assertNotNull(asm.getLastModified(), "GMT timestamp not parsed");
        long pubDate = 1483619690000L; // Thu, 05 Jan 17 12:34:50 GMT
        assertEquals(pubDate, asm.getLastModified().getTime(), "GMT timestamp");
        SiteMap rss = (SiteMap) asm;
        assertEquals(7, rss.getSiteMapUrls().size(), "Incorrect items count");
        Iterator<SiteMapURL> it = rss.getSiteMapUrls().iterator();
        assertPubDate("Local differential offset", "article_1", pubDate + 1000, it);
        assertPubDate("Short year", "article_2", pubDate + 2000, it);
        assertPubDate("No weekday", "article_3", pubDate + 3000, it);
        assertPubDate("No weekday and short year", "article_4", pubDate + 4000, it);
        assertPubDate("No time zone(incorrect)", "article_5", null, it);
        assertPubDate("Empty field", "article_6", null, it);
        assertPubDate("Missed field", "article_7", null, it);
    }

    private static void assertPubDate(String message, String path, Long pubDate, Iterator<SiteMapURL> it) {
        assertTrue(it.hasNext(), message + " item missed");
        SiteMapURL url = it.next();
        assertEquals("http://www.example.com/" + path, url.getUrl().toString(), message + " link");
        if (pubDate == null) {
            assertNull(url.getLastModified(), message + " pubDate not NULL");
        } else {
            assertNotNull(url.getLastModified(), message + " pubDate is missing");
            assertEquals(pubDate.longValue(), url.getLastModified().getTime(), message + " pub date");
        }
    }

    /**
     * The &lt;link&gt; and &lt;pubDate&gt; of the RSS channel (or the
     * &lt;link&gt; of the channel's &lt;image&gt;) must not be used for an item
     * without &lt;link&gt; or &lt;pubDate&gt;
     */
    @Test
    public void testRSSChannelLinkAndPubDateNotUsedForItem() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        URL url = new URI("http://www.example.com/rss.xml").toURL();
        long pubDate = 1483619690000L; // Thu, 05 Jan 17 12:34:50 GMT
        String channel = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<rss version=\"2.0\">\n<channel>\n" //
                        + "<title>Main channel</title>\n" //
                        + "<link>http://www.example.com/</link>\n" //
                        + "<pubDate>Thu, 05 Jan 2017 12:34:50 GMT</pubDate>\n";
        String image = "<image><url>http://www.example.com/logo.png</url><title>Main channel</title><link>http://www.example.com/about</link></image>\n";
        String lastItem = "<item><title>News number 2</title><link>http://www.example.com/article_2</link></item>\n</channel>\n</rss>";

        // no <link>, but a <guid> (a permalink by default)
        String rss = channel + "<item><title>News number 1</title><guid>http://www.example.com/article_1</guid></item>\n" + lastItem;
        AbstractSiteMap asm = parser.parseSiteMap(contentType, rss.getBytes(UTF_8), url);
        assertEquals(pubDate, asm.getLastModified().getTime(), "channel pub date");
        Iterator<SiteMapURL> it = ((SiteMap) asm).getSiteMapUrls().iterator();
        assertPubDate("Guid instead of link", "article_1", null, it);
        assertPubDate("Second item", "article_2", null, it);
        assertFalse(it.hasNext());

        // <link>, but no <pubDate>
        rss = channel + "<item><title>News number 1</title><link>http://www.example.com/article_1</link></item>\n" + lastItem;
        it = ((SiteMap) parser.parseSiteMap(contentType, rss.getBytes(UTF_8), url)).getSiteMapUrls().iterator();
        assertPubDate("Missed pub date", "article_1", null, it);
        assertPubDate("Second item", "article_2", null, it);
        assertFalse(it.hasNext());

        // neither <link> nor <guid>, after the channel's <image>
        rss = channel + image + "<item><title>News number 1</title><description>No link</description></item>\n" + lastItem;
        it = ((SiteMap) parser.parseSiteMap(contentType, rss.getBytes(UTF_8), url)).getSiteMapUrls().iterator();
        assertPubDate("Item without link skipped", "article_2", null, it);
        assertFalse(it.hasNext());
    }

    @Test
    public void testPartialSitemapsAllowed() throws UnknownFormatException, IOException, URISyntaxException {

        SiteMapParser parser = new SiteMapParser(false, true);
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>").append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">").append("<url>")
                        .append("<loc>http://www.example.com/</lo");

        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/subsection/sitemap.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(1, sm.getSiteMapUrls().size());
        assertFalse(sm.getSiteMapUrls().iterator().next().isValid());
    }

    @Test
    public void testFileLocationValidation() {
        // examples from https://www.sitemaps.org/protocol.html#location
        String baseUrl = "http://example.com/catalog/sitemap.xml";
        String testUrl = "http://example.com/catalog/show?item=233&user=3453";
        SiteMap sitemap = new SiteMap(baseUrl);
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), testUrl));

        testUrl = "http://example.com/image/show?item=233&user=3453";
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), testUrl));

        testUrl = "https://example.com/catalog/page1.php";
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), testUrl));

        // do not use / in query part to determine base location
        baseUrl = "https://example.com/index.php?route=path/sitemap";
        sitemap = new SiteMap(baseUrl);
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), testUrl));
    }

    @Test
    public void testFileLocationValidationEmptyPath() {
        // a URL with an empty path is the same as one with the path "/"
        SiteMap sitemap = new SiteMap("https://example.com/sitemap.xml");
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com"));
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com?page=2"));
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "http://example.com"));

        // example from https://www.sitemaps.org/protocol.html#location
        sitemap = new SiteMap("http://www.example.com:100/sitemap.xml");
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "http://www.example.com:100"));
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "http://www.example.com"));

        sitemap = new SiteMap("https://example.com/catalog/sitemap.xml");
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com"));
    }

    @Test
    public void testFileLocationValidationNotAStringPrefix() {
        // the host must match as a whole, not as a string prefix
        assertFalse(SiteMapParser.urlIsValid("https://example.co", "https://example.com/"));
        assertFalse(SiteMapParser.urlIsValid("https://example.com", "https://example.com.evil.org/"));
        assertFalse(SiteMapParser.urlIsValid("https://example.com", "https://example.com@evil.org/"));
        assertTrue(SiteMapParser.urlIsValid("https://example.com", "https://example.com/page.html"));

        // a base path without a trailing slash matches whole path segments
        assertFalse(SiteMapParser.urlIsValid("https://example.com/catalog", "https://example.com/catalogue/item"));
        assertTrue(SiteMapParser.urlIsValid("https://example.com/catalog", "https://example.com/catalog/item"));
        assertTrue(SiteMapParser.urlIsValid("https://example.com/catalog", "https://example.com/catalog"));

        // dot segments cannot leave the base location
        SiteMap sitemap = new SiteMap("https://example.com/catalog/sitemap.xml");
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com/catalog/../admin/page.html"));
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com/catalog/./page.html"));

        // host and scheme are case-insensitive, a default port is the same as
        // no port (RFC 3986, section 6.2.2.1 and 6.2.3)
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "HTTPS://Example.COM/catalog/page.html"));
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com:443/catalog/page.html"));
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com:8443/catalog/page.html"));

        // the path is still compared case-sensitively and as it is encoded
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://example.com/Catalog/page.html"));
    }

    @Test
    public void testFileLocationValidationInternationalizedHost() {
        // the dotless i (U+0131) is not "i": its host is another one
        // (xn--lnk-jua.example.com), even though String.equalsIgnoreCase()
        // would match it with link.example.com
        SiteMap sitemap = new SiteMap("https://link.example.com/sitemap.xml");
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://l\u0131nk.example.com/page.html"));
        assertFalse(SiteMapParser.urlIsValid("https://l\u0131nk.example.com/", "https://link.example.com/page.html"));

        // the sharp s (U+00DF) is "ss" in IDNA2003 but not in IDNA2008, where
        // its host is xn--fa-hia.example
        sitemap = new SiteMap("https://fass.example/sitemap.xml");
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://fa\u00df.example/page.html"));

        // a host name with non-ASCII characters must be the same string
        sitemap = new SiteMap("https://b\u00fccher.example/sitemap.xml");
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://b\u00fccher.example/page.html"));
        assertFalse(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "https://bucher.example/page.html"));
    }

    @Test
    public void testFileLocationValidationSiteMap() {
        SiteMap sitemap = new SiteMap("https://example.com/catalog/sitemap.xml");
        assertTrue(SiteMapParser.urlIsValid(sitemap, "https://example.com/catalog/page.html"));
        assertTrue(SiteMapParser.urlIsValid(sitemap, "HTTPS://Example.COM:443/catalog/./page.html"));
        assertFalse(SiteMapParser.urlIsValid(sitemap, "https://example.com/catalog/../admin/page.html"));
        assertFalse(SiteMapParser.urlIsValid(sitemap, "page.html"));

        // a sitemap without a valid URL has no base URL
        assertFalse(SiteMapParser.urlIsValid(new SiteMap("sitemap.xml"), "https://example.com/catalog/page.html"));
        assertFalse(SiteMapParser.urlIsValid(new SiteMap(), "https://example.com/catalog/page.html"));
    }

    @Test
    public void testFileLocationValidationPercentEncodedPath() throws UnknownFormatException, IOException, URISyntaxException {
        // the path of the sitemap URL is already percent-encoded and must not
        // be encoded a second time
        SiteMap sitemap = new SiteMap("http://example.com/caf%C3%A9/sitemap.xml");
        assertEquals("http://example.com/caf%C3%A9/", sitemap.getBaseUrl());
        assertTrue(SiteMapParser.urlIsValid(sitemap.getBaseUrl(), "http://example.com/caf%C3%A9/menu.html"));

        sitemap = new SiteMap("http://example.com/a%20b/sitemap.xml");
        assertEquals("http://example.com/a%20b/", sitemap.getBaseUrl());

        SiteMapParser parser = new SiteMapParser();
        String scontent = "http://example.com/caf%C3%A9/menu.html\nhttp://example.com/caf%C3%A9/drinks.html";
        URL url = new URI("http://example.com/caf%C3%A9/sitemap.txt").toURL();
        AbstractSiteMap asm = parser.parseSiteMap("text/plain", scontent.getBytes(UTF_8), url);
        SiteMap sm = (SiteMap) asm;
        assertEquals(2, sm.getSiteMapUrls().size());
        for (SiteMapURL u : sm.getSiteMapUrls()) {
            assertTrue(u.isValid(), u.toString());
        }

        scontent = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" //
                        + "<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">" //
                        + "<url><loc>http://example.com/caf%C3%A9/menu.html</loc></url>" //
                        + "</urlset>";
        url = new URI("http://example.com/caf%C3%A9/sitemap.xml").toURL();
        asm = parser.parseSiteMap("text/xml", scontent.getBytes(UTF_8), url);
        sm = (SiteMap) asm;
        assertEquals(1, sm.getSiteMapUrls().size());
    }

    @Test
    public void testUrlLocUrl() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser(false);
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>") //
                        .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">") //
                        .append("<url><loc><url>") //
                        .append("<![CDATA[http://jobs.optistaffing.com/EXPERIENCED-DISPATCHER-NEEDED-NOW----Jobs-in-Vancouver-WA/2333221]]>") //
                        .append("</url>").append("</loc>") //
                        .append("<lastmod>2015-04-28</lastmod>") //
                        .append("<changefreq>daily</changefreq>") //
                        .append("</url></urlset>");

        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/subsection/sitemap.xml").toURL();
        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(false, asm.isIndex());
        assertEquals(true, asm instanceof SiteMap);

        SiteMap sm = (SiteMap) asm;
        assertEquals(1, sm.getSiteMapUrls().size());
        assertFalse(sm.getSiteMapUrls().iterator().next().isValid());
    }

    @Test
    public void testPartialSitemapIndicesAllowed() throws UnknownFormatException, IOException, URISyntaxException {

        SiteMapParser parser = new SiteMapParser(false, true);
        String contentType = "text/xml";
        StringBuilder scontent = new StringBuilder(1024);
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>").append("<sitemapindex xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">")
                        .append("<sitemap><loc>http://www.example.com/sitemap1.xml.gz</loc><las");
        byte[] content = scontent.toString().getBytes(UTF_8);

        URL url = new URI("http://www.example.com/subsection/sitemap.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        assertEquals(true, asm.isIndex());
        assertEquals(true, asm instanceof SiteMapIndex);

        SiteMapIndex smi = (SiteMapIndex) asm;
        assertEquals(1, smi.getSitemaps().size());
    }

    @Test
    public void testWalkSiteMap() throws UnknownFormatException, IOException, URISyntaxException {
        SiteMapParser parser = new SiteMapParser();
        String contentType = "text/xml";
        byte[] content = getXMLSitemapAsBytes();
        URL url = new URI("http://www.example.com/sitemap.xml").toURL();

        AbstractSiteMap asm = parser.parseSiteMap(contentType, content, url);
        final List<SiteMapURL> urls = new ArrayList<>();

        parser.walkSiteMap(asm, urls::add);
        assertEquals(((SiteMap) asm).getSiteMapUrls().size(), urls.size());
    }

    /**
     * @return good simple default XML sitemap as UTF-8 encoded byte array
     */
    private byte[] getXMLSitemapAsBytes() {
        StringBuilder scontent = new StringBuilder(1024);
        return getXMLSitemapAsBytes(scontent);
    }

    /**
     * See {@link #getXMLSitemapAsBytes()}.
     * 
     * @param scontent
     *            The sitemap content is appended to the passed StringBuilder
     *            which allows to prefix/suffix the sitemap content or get the
     *            encoding from the StringBuilder in a different encoding (not
     *            UTF-8).
     * @return content of passed StringBuilder plus appended sitemap content as
     *         UTF-8 encoded bytes
     */
    private byte[] getXMLSitemapAsBytes(StringBuilder scontent) {
        scontent.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        scontent.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        for (String[] surl : SITEMAP_URLS) {
            scontent.append(" <url>\n  <loc>").append(surl[0]).append("</loc>\n");
            if (surl[1] != null) {
                scontent.append("  <lastmod>").append(surl[1]).append("</lastmod>\n");
            }
            if (surl[2] != null) {
                scontent.append("  <changefreq>").append(surl[2]).append("</changefreq>\n");
            }
            if (surl[3] != null) {
                scontent.append("  <priority>").append(surl[3]).append("</priority>\n");
            }
            scontent.append(" </url>\n");
        }
        scontent.append("</urlset>");

        return scontent.toString().getBytes(UTF_8);
    }

    /**
     * Read a test resource file and return its content as byte array.
     * 
     * @param resourceName
     *            path to the resource file
     * @return byte content of the file
     * @throws IOException
     */
    protected static byte[] getResourceAsBytes(String resourceName) throws IOException {
        File file = new File(resourceName);
        InputStream is = new FileInputStream(file);
        return IOUtils.toByteArray(is);
    }

    private static String[][] SITEMAP_URLS = { { "http://www.example.com/", "2005-01-01", "monthly", "0.8" },
                    { "http://www.example.com/catalog?desc=vacation_hawaii&amp;item=12", null, "weekly", null }, //
                    { "http://www.example.com/catalog?desc=vacation_new_zealand&amp;item=73", "2004-12-23", "weekly", null }, //
                    { "http://www.example.com/catalog?desc=vacation_newfoundland&amp;item=74", "2004-12-23T18:00:15&#43;00:00", null, "0.3" }, //
                    { "http://www.example.com/catalog?desc=vacation_usa&amp;item=83", "2004-11-23", null, null } };

    private static void validateSiteMapUrl(int i, SiteMapURL u) {
        assertEquals(SITEMAP_URLS[i][0].replaceAll("&amp;", "&"), u.getUrl().toExternalForm());
        if (SITEMAP_URLS[i][1] != null) {
            assertNotNull(u.getLastModified(), "No <lastmod>" + SITEMAP_URLS[i][1] + "</lastmod>");
        }
        if (SITEMAP_URLS[i][2] != null) {
            assertEquals(SITEMAP_URLS[i][2], u.getChangeFrequency().toString().toLowerCase(Locale.ROOT), "Wrong <changefreq>" + SITEMAP_URLS[i][2] + "</changefreq>");
        }
        if (SITEMAP_URLS[i][3] != null) {
            assertEquals(Double.parseDouble(SITEMAP_URLS[i][3]), u.getPriority(), .0001, "Wrong <priority>" + SITEMAP_URLS[i][3] + "</priority>");
        }
    }
}
