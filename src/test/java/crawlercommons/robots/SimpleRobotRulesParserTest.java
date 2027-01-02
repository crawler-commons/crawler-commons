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

package crawlercommons.robots;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

public class SimpleRobotRulesParserTest {
    private static final String LF = "\n";
    private static final String CR = "\r";
    private static final String CRLF = "\r\n";
    private static final String FAKE_ROBOTS_URL = "http://domain.com";

    private static BaseRobotRules createRobotRules(String crawlerName, String content) {
        return createRobotRules(crawlerName, content.getBytes(UTF_8), true);
    }

    public static BaseRobotRules createRobotRules(String crawlerName, String content, boolean exactUserAgentMatching) {
        return createRobotRules(crawlerName, content.getBytes(UTF_8), exactUserAgentMatching);
    }

    public static BaseRobotRules createRobotRules(String crawlerName, byte[] contentBytes) {
        return createRobotRules(crawlerName, contentBytes, true);
    }

    private static BaseRobotRules createRobotRules(String crawlerName, byte[] contentBytes, boolean exactUserAgentMatching) {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.setExactUserAgentMatching(exactUserAgentMatching);
        return robotParser.parseContent(FAKE_ROBOTS_URL, contentBytes, "text/plain", crawlerName);
    }

    public static BaseRobotRules createRobotRules(String[] crawlerNames, String content, boolean exactUserAgentMatching) {
        return createRobotRules(crawlerNames, content.getBytes(UTF_8), exactUserAgentMatching);
    }

    public static BaseRobotRules createRobotRules(String[] crawlerNames, byte[] contentBytes, boolean exactUserAgentMatching) {
        return createRobotRules(Arrays.asList(crawlerNames), contentBytes, exactUserAgentMatching);
    }

    public static BaseRobotRules createRobotRules(Collection<String> crawlerNames, String content, boolean exactUserAgentMatching) {
        return createRobotRules(crawlerNames, content.getBytes(UTF_8), exactUserAgentMatching);
    }

    public static BaseRobotRules createRobotRules(Collection<String> crawlerNames, byte[] contentBytes, boolean exactUserAgentMatching) {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.setExactUserAgentMatching(exactUserAgentMatching);
        return robotParser.parseContent(FAKE_ROBOTS_URL, contentBytes, "text/plain", crawlerNames);
    }

    @Test
    void testEmptyRules() {
        BaseRobotRules rules = createRobotRules("anybot", "");
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testQueryParamInDisallow() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /index.cfm?fuseaction=sitesearch.results*";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://searchservice.domain.com/index.cfm?fuseaction=sitesearch.results&type=People&qry=california&pg=2"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = { //
                    "Disallow: /index.html|http://www.fict.com/|True", //
                    "Disallow: /index.html|http://www.fict.com/index.html|False", //
                    "Disallow: /a/index.html|http://www.fict.com/a/|True", //
                    "Disallow: /a/index.html|http://www.fict.com/a/index.html|False", //
                    "Disallow: /myindex.html|http://www.fict.com/my|True", //
                    "Disallow: /myindex.html|http://www.fict.com/myindex.html|False", //
                    "Disallow: /*index.html|http://www.fict.com/|True", //
                    "Disallow: /*index.html|http://www.fict.com/a/b|True", //
                    "Disallow: /*index.html|http://www.fict.com/a/index.html|False", //
                    "Disallow: *index.html|http://www.fict.com/x|True" })
    void testIndexHtmlFallbackNotAppliedToDisallow(String rule, String urlStr, boolean isAllowed) {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + rule + CRLF;
        BaseRobotRules rules = createRobotRules("anybot", robotsTxt);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = { //
                    "Allow: /index.html|http://www.fict.com/|True", //
                    "Allow: /index.html|http://www.fict.com/other|False", //
                    "Allow: /a/index.html|http://www.fict.com/a/|True", //
                    "Allow: /a/index.html|http://www.fict.com/a/index.htm|False", //
                    "Allow: /a/index.html|http://www.fict.com/a/index.html|True", //
                    "Allow: /index.html*|http://www.fict.com/|False", //
                    "Allow: /*index.html|http://www.fict.com/|False", //
                    "Allow: /*index.html|http://www.fict.com/a/b|False", //
                    "Allow: /myindex.html|http://www.fict.com/my|False", //
                    "Allow: /myindex.html|http://www.fict.com/myindex.html|True", //
                    "Allow: /index.htmfoo|http://www.fict.com/|False", //
                    "Allow: /a/index.html$|http://www.fict.com/a/|True", //
                    "Allow: /a/index.html?x=1|http://www.fict.com/a/|False", //
                    "Allow: /index.html/index.html|http://www.fict.com/|False", //
                    "Allow: /index.html/index.html|http://www.fict.com/index.html/|True", //
                    "Allow: /index.html|http://www.fict.com/?q=1|False", //
                    "Allow: /a/index.html?r=/b|http://www.fict.com/a/|False", //
                    "Allow: /*/index.html|http://www.fict.com/a/b/|True", //
                    "Allow: /*/index.html|http://www.fict.com/|False", //
                    "Allow: /index.htm|http://www.fict.com/|True", //
                    "Allow: *index.html|http://www.fict.com/x|False", //
                    "Allow: /index.htm$|http://www.fict.com/|True", //
                    "Allow: /index.html.it$|http://www.fict.com/|False", //
                    "Allow: /index.html.it$|http://www.fict.com/index.html.it|True" })
    void testIndexHtmlFallbackAppliedToAllowOnly(String rule, String urlStr, boolean isAllowed) {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + rule + CRLF //
                        + "Disallow: /" + CRLF;
        BaseRobotRules rules = createRobotRules("anybot", robotsTxt);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @Test
    void testIndexHtmlFallbackAllowWinsTie() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /index.html" + CRLF //
                        + "Disallow: /$" + CRLF;
        BaseRobotRules rules = createRobotRules("anybot", robotsTxt);
        assertTrue(rules.isAllowed("http://www.fict.com/"));
    }

    @Test
    void testIndexHtmlFallbackLongerDisallowWins() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /index.html" + CRLF //
                        + "Disallow: /*$" + CRLF;
        BaseRobotRules rules = createRobotRules("anybot", robotsTxt);
        assertFalse(rules.isAllowed("http://www.fict.com/"));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.com/fish", //
                    "False, http://www.fict.com/fish.html", //
                    "False, http://www.fict.com/fish/salmon.html", //
                    "False, http://www.fict.com/fishheads", //
                    "False, http://www.fict.com/fishheads/yummy.html", //
                    "False, http://www.fict.com/fish.php?id=anything", //
                    "True, http://www.fict.com/Fish.asp", //
                    "True, http://www.fict.com/catfish", //
                    "True, http://www.fict.com/?id=fish", //
                    "True, http://www.fict.com/fis" })
    void testGooglePatternMatching1(boolean isAllowed, String urlStr) {
        // Test for /fish
        final String simpleRobotsTxt1 = "User-agent: *" + CRLF //
                        + "Disallow: /fish" + CRLF;
        BaseRobotRules rule1 = createRobotRules("anybot", simpleRobotsTxt1);
        assertEquals(isAllowed, rule1.isAllowed(urlStr));

        // Test for /fish*
        final String simpleRobotsTxt2 = "User-agent: *" + CRLF //
                        + "Disallow: /fish*" + CRLF;
        BaseRobotRules rule2 = createRobotRules("anybot", simpleRobotsTxt2);
        assertEquals(isAllowed, rule2.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.com/fish/", //
                    "False, http://www.fict.com/fish/?id=anything", //
                    "False, http://www.fict.com/fish/salmon.htm", //
                    "True, http://www.fict.com/fish", //
                    "True, http://www.fict.com/fish.html", //
                    "True, http://www.fict.com/Fish/Salmon.asp" })
    void testGooglePatternMatching2(boolean isAllowed, String urlStr) {
        // Test for /fish
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /fish/" + CRLF;
        BaseRobotRules rule = createRobotRules("anybot", simpleRobotsTxt);
        assertEquals(isAllowed, rule.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.com/filename.php", //
                    "False, http://www.fict.com/folder/filename.php", //
                    "False, http://www.fict.com/folder/filename.php?parameters", //
                    "False, http://www.fict.com/folder/any.php.file.html", //
                    "False, http://www.fict.com/filename.php/", //
                    "True, http://www.fict.com/", //
                    "True, http://www.fict.com/windows.PHP" })
    void testGooglePatternMatching3(boolean isAllowed, String urlStr) {
        // Test for /*.php
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /*.php" + CRLF;
        BaseRobotRules rule = createRobotRules("anybot", simpleRobotsTxt);
        assertEquals(isAllowed, rule.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.com/filename.php", //
                    "False, http://www.fict.com/folder/filename.php", //
                    "True, http://www.fict.com/filename.php?parameters", //
                    "True, http://www.fict.com/filename.php/", //
                    "True, http://www.fict.com/filename.php5", //
                    "True, http://www.fict.com/windows.PHP" })
    void testGooglePatternMatching4(boolean isAllowed, String urlStr) {
        // Test for /*.php$
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /*.php$" + CRLF;
        BaseRobotRules rule = createRobotRules("anybot", simpleRobotsTxt);
        assertEquals(isAllowed, rule.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.com/fish.php", //
                    "False, http://www.fict.com/fishheads/catfish.php?parameters", //
                    "True, http://www.fict.com/Fish.PHP" })
    void testGooglePatternMatching5(boolean isAllowed, String urlStr) {
        // Test for /fish*.php
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /fish*.php" + CRLF;
        BaseRobotRules rule = createRobotRules("anybot", simpleRobotsTxt);
        assertEquals(isAllowed, rule.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.com/fish.php", //
                    "False, http://www.fict.com/superfishheads/catfish.php?parameters", //
                    "True, http://www.fict.com/fishheads/catfish.htm" })
    void testGooglePatternMatching6(boolean isAllowed, String urlStr) {
        // Test rule with multiple '*' characters
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /*fish*.php" + CRLF;
        BaseRobotRules rule = createRobotRules("anybot", simpleRobotsTxt);
        assertEquals(isAllowed, rule.isAllowed(urlStr));
    }

    @Test
    void testCommentedOutLines() {
        final String simpleRobotsTxt = "#user-agent: testAgent" + LF + LF //
                        + "#allow: /index.html" + LF //
                        + "#allow: /test" + LF //
                        + LF //
                        + "#user-agent: test" + LF + LF //
                        + "#allow: /index.html" + LF //
                        + "#disallow: /test" + LF //
                        + LF //
                        + "#user-agent: someAgent" + LF + LF //
                        + "#disallow: /index.html" + LF //
                        + "#disallow: /test" + LF + LF;

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testRobotsTxtAlwaysAllowed() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("any-darn-crawler", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/robots.txt"));
    }

    @Test
    void testAgentNotListed() {
        // Access is assumed to be allowed, if no rules match an agent.
        final String simpleRobotsTxt = "User-agent: crawler1" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /" + CRLF //
                        + CRLF //
                        + "User-agent: crawler2" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("crawler3", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/index.html"));
    }

    @Test
    void testNonAsciiEncoding() {
        final String simpleRobotsTxt = "User-agent: *" + " # \u00A2 \u20B5" + CRLF //
                        + "Disallow:";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testUnicodeUnescapedPaths() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /bücher/" + CRLF //
                        + "Disallow: /k%C3%B6nyvek/" + CRLF //
                        + CRLF //
                        + "User-agent: GoodBot" + CRLF //
                        + "Allow: /";

        BaseRobotRules rules = createRobotRules("mybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("https://www.example.com/"));

        // test using escaped and unescaped URLs
        assertFalse(rules.isAllowed("https://www.example.com/b%C3%BCcher/book1.html"));
        assertFalse(rules.isAllowed("https://www.example.com/bücher/book2.html"));

        // (for completeness) check also escaped path in robots.txt
        assertFalse(rules.isAllowed("https://www.example.com/k%C3%B6nyvek/book1.html"));
        assertFalse(rules.isAllowed("https://www.example.com/könyvek/book2.html"));

        // test invalid encoding: invalid encoded characters should not break
        // parsing of rules below
        rules = createRobotRules("goodbot", simpleRobotsTxt.getBytes(StandardCharsets.ISO_8859_1));
        assertTrue(rules.isAllowed("https://www.example.com/"));
        assertTrue(rules.isAllowed("https://www.example.com/b%C3%BCcher/book1.html"));

        // test invalid encoding: only rules with invalid characters should be
        // ignored
        rules = createRobotRules("mybot", simpleRobotsTxt.getBytes(StandardCharsets.ISO_8859_1));
        assertTrue(rules.isAllowed("https://www.example.com/"));
        assertFalse(rules.isAllowed("https://www.example.com/k%C3%B6nyvek/book1.html"));
        assertFalse(rules.isAllowed("https://www.example.com/könyvek/book2.html"));
        // if URL paths in disallow rules are not properly encoded, these two
        // URLs are not matched:
        // assertFalse(rules.isAllowed("https://www.example.com/b%C3%BCcher/book2.html"));
        // assertFalse(rules.isAllowed("https://www.example.com/bücher/book1.html"));
    }

    @ParameterizedTest
    @CsvSource({ // Tests for percent-encoded characters with special semantics
                 // in allow/disallow statements:
                 // (a) must not trim percent-encoded white space
                    "True, /*%20, https://www.example.com/", //
                    "False, /*%20, https://www.example.com/foobar%20/", //
                    "True, /*%20, https://www.example.com/foobar/", //
                    // (b) match literal %2F in URL path, but do not match a
                    // slash
                    "True, /*%2F*, https://www.example.com/path/index.html", //
                    "False, /*%2F*, https://www.example.com/topic/9%2F11/index.html", //
                    "False, /topic/9%2F11/, https://www.example.com/topic/9%2F11/index.html", //
                    "False, /topic/9%2F11/, https://www.example.com/topic/9%2f11/index.html", //
                    "False, /q?*mime=application%2Fpdf, https://www.example.com/q?mime=application%2Fpdf", //
                    // (c) percent-encoded dollar and asterisk (*)
                    "False, /$, https://www.example.com/", //
                    "True, /$, https://www.example.com/foobar", //
                    "True, /%24, https://www.example.com/", //
                    "False, /%24, https://www.example.com/%24100", //
                    "False, /%24, https://www.example.com/$100", //
                    "True, /search/%2A/, https://www.example.com/search/foobar/", //
                    "False, /search/%2A/, https://www.example.com/search/%2A/", //
                    "False, /search/%2A/, https://www.example.com/search/%2a/", //
                    "False, /search/%2a/, https://www.example.com/search/%2a/", //
                    "False, /search/%2a/, https://www.example.com/search/*/", //
                    "False, /search/*/, https://www.example.com/search/foobar/", //
                    // examples from RFC 9309, 2.2.2. The "Allow" and "Disallow"
                    // Lines
                    // https://www.rfc-editor.org/rfc/rfc9309.html#name-the-allow-and-disallow-line
                    "False, /foo/bar?baz=quz, https://www.example.com/foo/bar?baz=quz", //
                    // See the comment in
                    // https://github.com/google/robotstxt/blob/master/robots_test.cc
                    // "Percent encoding URIs in the rules is unnecessary."
                    // and "/foo/bar?baz=http://foo.bar stays unencoded."
                    "False, /foo/bar?baz=https://foo.bar, https://www.example.com/foo/bar?baz=https://foo.bar", //
                    "False, /foo/bar?baz=https%3A%2F%2Ffoo.bar, https://www.example.com/foo/bar?baz=https%3A%2F%2Ffoo.bar", //
                    "False, /foo/bar/\u30C4, https://www.example.com/foo/bar/%E3%83%84", //
                    "False, /foo/bar/%E3%83%84, https://www.example.com/foo/bar/%E3%83%84", //
                    "False, /foo/bar/%62%61%7A, https://www.example.com/foo/bar/baz", //
                    // examples from RFC 9309, 2.2.3. Special Characters
                    // https://www.rfc-editor.org/rfc/rfc9309.html#name-special-characters
                    "False, /path/file-with-a-%2A.html, https://www.example.com/path/file-with-a-*.html", //
                    "True, /path/file-with-a-%2A.html, https://www.example.com/path/file-with-a-foo.html", //
                    "False, /path/file-with-a-%2A.html, https://www.example.com/path/file-with-a-%2A.html", //
                    "False, /path/foo-%24, https://www.example.com/path/foo-$", //
                    "True, /path/foo-%24, https://www.example.com/path/foo-", //
                    "False, /path/foo-%24, https://www.example.com/path/foo-%24", //
    })
    void testEscapedPaths(boolean isAllowed, String disallowPath, String urlStr) {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: " + disallowPath + CRLF //
                        + "Allow: /";
        BaseRobotRules rules = createRobotRules("mybot", simpleRobotsTxt);
        String msg = urlStr + " should " + (isAllowed ? "not" : "") + " be disallowed by rule Disallow: " + disallowPath;
        assertEquals(isAllowed, rules.isAllowed(urlStr), msg);
    }

    @ParameterizedTest
    @CsvSource({ // A wildcard before the end anchor `$` must let the last
                 // piece match at the end of the path, not only at its first
                 // occurrence
                    "False, */$, https://www.example.com/a/", //
                    "False, */$, https://www.example.com/a/b/", //
                    "False, /*/$, https://www.example.com/a/b/", //
                    "False, /a*/$, https://www.example.com/a/b/", //
                    "False, /*.html$, https://www.example.com/a.html/b.html", //
                    "False, /*a*b$, https://www.example.com/ab/ab", //
                    "True, */$, https://www.example.com/a/b", //
                    "True, /*.html$, https://www.example.com/a.html/b.htm", //
                    "True, /a*/$, https://www.example.com/b/a/", //
    })
    void testWildcardBeforeEndAnchor(boolean isAllowed, String disallowPath, String urlStr) {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: " + disallowPath + CRLF //
                        + "Allow: /";
        BaseRobotRules rules = createRobotRules("mybot", simpleRobotsTxt);
        String msg = urlStr + " should " + (isAllowed ? "not" : "") + " be disallowed by rule Disallow: " + disallowPath;
        assertEquals(isAllowed, rules.isAllowed(urlStr), msg);
    }

    @Test
    void testSimplestAllowAll() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow:";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    // https://github.com/crawler-commons/crawler-commons/issues/215
    @Test
    void testDisallowWithQueryOnly() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://www.example.com"));
        assertFalse(rules.isAllowed("http://www.example.com?q=a"));
    }

    @ParameterizedTest
    @CsvSource({ "True, http://www.fict.org/", //
                    "True, http://www.fict.org/index.html" })
    void testMixedEndings1(boolean isAllowed, String urlStr) {
        final String mixedEndingsRobotsTxt = "# /robots.txt for http://www.fict.org/" + CRLF //
                        + "# comments to webmaster@fict.org" + CRLF //
                        + "User-agent: unhipbot" + LF //
                        + "Disallow: /" + CR //
                        + CRLF //
                        + "User-agent: webcrawler" + LF //
                        + "User-agent: excite" + CR //
                        + "Disallow: " + "\u0085" + CR //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /org/plans.html" + LF //
                        + "Allow: /org/" + CR //
                        + "Allow: /serv" + CRLF //
                        + "Allow: /~mak" + LF //
                        + "Disallow: /" + CRLF;

        BaseRobotRules rules = createRobotRules("WebCrawler/3.0", mixedEndingsRobotsTxt, false);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.org/", //
                    "False, http://www.fict.org/index.html", //
                    "True, http://www.fict.org/robots.txt", //
                    "True, http://www.fict.org/server.html", //
                    "True, http://www.fict.org/services/fast.html", //
                    "True, http://www.fict.org/services/slow.html", //
                    "False, http://www.fict.org/orgo.gif", //
                    "True, http://www.fict.org/org/about.html", //
                    "False, http://www.fict.org/org/plans.html", //
                    "False, http://www.fict.org/%7Ejim/jim.html", //
                    "True, http://www.fict.org/%7Emak/mak.html" })
    void testMixedEndings2(boolean isAllowed, String urlStr) {
        final String mixedEndingsRobotsTxt = "# /robots.txt for http://www.fict.org/" + CRLF //
                        + "# comments to webmaster@fict.org" + LF + CR //
                        + "User-agent: unhipbot" + LF //
                        + "Disallow: /" + CR //
                        + "" + CRLF //
                        + "User-agent: webcrawler" + LF //
                        + "User-agent: excite" + CR //
                        + "Disallow: " + "\u0085" + CR //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /org/plans.html" + LF //
                        + "Allow: /org/" + CR //
                        + "Allow: /serv" + CRLF //
                        + "Allow: /~mak" + LF //
                        + "Disallow: /" + CRLF;

        BaseRobotRules rules = createRobotRules("Unknown/1.0", mixedEndingsRobotsTxt);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.org/", //
                    "False, http://www.fict.org/index.html", //
                    "True, http://www.fict.org/robots.txt", //
                    "False, http://www.fict.org/server.html", //
                    "False, http://www.fict.org/services/fast.html", //
                    "False, http://www.fict.org/services/slow.html", //
                    "False, http://www.fict.org/orgo.gif", //
                    "False, http://www.fict.org/org/about.html", //
                    "False, http://www.fict.org/org/plans.html", //
                    "False, http://www.fict.org/%7Ejim/jim.html", //
                    "False, http://www.fict.org/%7Emak/mak.html" })
    void testRfpCases(boolean isAllowed, String urlStr) {
        // Run through all of the tests that are part of the robots.txt RFP
        // http://www.robotstxt.org/norobots-rfc.txt
        final String rfpExampleRobotsTxt = "# /robots.txt for http://www.fict.org/" + CRLF //
                        + "# comments to webmaster@fict.org" + CRLF //
                        + CRLF //
                        + "User-agent: unhipbot" + CRLF //
                        + "Disallow: /" + CRLF //
                        + "" + CRLF //
                        + "User-agent: webcrawler" + CRLF //
                        + "User-agent: excite" + CRLF //
                        + "Disallow: " + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /org/plans.html" + CRLF //
                        + "Allow: /org/" + CRLF //
                        + "Allow: /serv" + CRLF //
                        + "Allow: /~mak" + CRLF //
                        + "Disallow: /" + CRLF;

        BaseRobotRules rules;

        rules = createRobotRules("UnhipBot/0.1", rfpExampleRobotsTxt, false);
        assertEquals(isAllowed, rules.isAllowed(urlStr));

        rules = createRobotRules("WebCrawler/3.0", rfpExampleRobotsTxt, false);
        assertTrue(rules.isAllowed(urlStr));

        rules = createRobotRules("Excite/1.0", rfpExampleRobotsTxt, false);
        assertTrue(rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, http://www.fict.org/", //
                    "False, http://www.fict.org/index.html", //
                    "True, http://www.fict.org/robots.txt", //
                    "True, http://www.fict.org/server.html", //
                    "True, http://www.fict.org/services/fast.html", //
                    "True, http://www.fict.org/services/slow.html", //
                    "False, http://www.fict.org/orgo.gif", //
                    "True, http://www.fict.org/org/about.html", //
                    "False, http://www.fict.org/org/plans.html", //
                    "False, http://www.fict.org/%7Ejim/jim.html", //
                    "True, http://www.fict.org/%7Emak/mak.html" })
    void testRfpCases2(boolean isAllowed, String urlStr) {
        // Run through all of the tests that are part of the robots.txt RFP
        // http://www.robotstxt.org/norobots-rfc.txt
        final String rfpExampleRobotsTxt = "# /robots.txt for http://www.fict.org/" + CRLF //
                        + "# comments to webmaster@fict.org" + CRLF //
                        + CRLF //
                        + "User-agent: unhipbot" + CRLF //
                        + "Disallow: /" + CRLF //
                        + "" + CRLF //
                        + "User-agent: webcrawler" + CRLF //
                        + "User-agent: excite" + CRLF //
                        + "Disallow: " + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /org/plans.html" + CRLF //
                        + "Allow: /org/" + CRLF //
                        + "Allow: /serv" + CRLF //
                        + "Allow: /~mak" + CRLF //
                        + "Disallow: /" + CRLF;

        BaseRobotRules rules = createRobotRules("Unknown/1.0", rfpExampleRobotsTxt);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "False, False, http://www.domain.com/a", //
                    "False, False, http://www.domain.com/a/", //
                    "False, False, http://www.domain.com/a/bloh/foo.html", //
                    "True, True, http://www.domain.com/b", //
                    "False, False, http://www.domain.com/b/a", //
                    "False, False, http://www.domain.com/b/a/index.html", //
                    "True, True, http://www.domain.com/b/b/foo.html", //
                    "True, True, http://www.domain.com/c", //
                    "True, True, http://www.domain.com/c/a", //
                    "True, True, http://www.domain.com/c/a/index.html", //
                    "True, True, http://www.domain.com/c/b/foo.html", //
                    "True, False, http://www.domain.com/d", //
                    "True, False, http://www.domain.com/d/a", //
                    "True, True, http://www.domain.com/e/a/index.html", //
                    "True, True, http://www.domain.com/e/d", //
                    "True, False, http://www.domain.com/e/d/foo.html", //
                    "True, True, http://www.domain.com/e/doh.html", //
                    "True, True, http://www.domain.com/f/index.html", //
                    "True, False, http://www.domain.com/foo/bar/baz.html", //
                    "True, True, http://www.domain.com/f/" })
    void testNutchCases(boolean isAllowed, boolean isMergeAllowed, String urlStr) {
        // Run through the Nutch test cases.
        final String nutchRobotsTxt = "User-Agent: Agent1 #foo" + CR //
                        + "Disallow: /a" + CR //
                        + "Disallow: /b/a" + CR //
                        + "#Disallow: /c" + CR //
                        + "" + CR + "" + CR //
                        + "User-Agent: Agent2 Agent3#foo" + CR //
                        + "User-Agent: Agent4" + CR //
                        + "Disallow: /d" + CR //
                        + "Disallow: /e/d/" + CR //
                        + "" + CR //
                        + "User-Agent: *" + CR //
                        + "Disallow: /foo/bar/" + CR;

        BaseRobotRules rules;

        rules = createRobotRules("Agent1", nutchRobotsTxt);
        assertEquals(isAllowed, rules.isAllowed(urlStr));

        // Note that SimpleRobotRulesParser now merges all matching user agent
        // rules.
        rules = createRobotRules("Agent5,Agent2,Agent1,Agent3,*", nutchRobotsTxt, false);
        assertEquals(isMergeAllowed, rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "True, http://www.domain.com/a", //
                    "True, http://www.domain.com/a/", //
                    "True, http://www.domain.com/a/bloh/foo.html", //
                    "True, http://www.domain.com/b", //
                    "True, http://www.domain.com/b/a", //
                    "True, http://www.domain.com/b/a/index.html", //
                    "True, http://www.domain.com/b/b/foo.html", //
                    "True, http://www.domain.com/c", //
                    "True, http://www.domain.com/c/a", //
                    "True, http://www.domain.com/c/a/index.html", //
                    "True, http://www.domain.com/c/b/foo.html", //
                    "False, http://www.domain.com/d", //
                    "False, http://www.domain.com/d/a", //
                    "True, http://www.domain.com/e/a/index.html", //
                    "True, http://www.domain.com/e/d", //
                    "False, http://www.domain.com/e/d/foo.html", //
                    "True, http://www.domain.com/e/doh.html", //
                    "True, http://www.domain.com/f/index.html", //
                    "True, http://www.domain.com/foo/bar/baz.html", //
                    "True, http://www.domain.com/f/" })
    void testNutchCases2(boolean isAllowed, String urlStr) {
        // Run through the Nutch test cases.
        final String nutchRobotsTxt = "User-Agent: Agent1 #foo" + CR //
                        + "Disallow: /a" + CR //
                        + "Disallow: /b/a" + CR //
                        + "#Disallow: /c" + CR //
                        + "" + CR //
                        + "" + CR //
                        + "User-Agent: Agent2 Agent3#foo" + CR //
                        + "User-Agent: Agent4" + CR //
                        + "Disallow: /d" + CR //
                        + "Disallow: /e/d/" + CR //
                        + "" + CR //
                        + "User-Agent: *" + CR //
                        + "Disallow: /foo/bar/" + CR;

        BaseRobotRules rules;

        rules = createRobotRules("Agent2", nutchRobotsTxt, false);
        assertEquals(isAllowed, rules.isAllowed(urlStr));

        rules = createRobotRules("Agent3", nutchRobotsTxt, false);
        assertEquals(isAllowed, rules.isAllowed(urlStr));

        rules = createRobotRules("Agent4", nutchRobotsTxt, false);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @ParameterizedTest
    @CsvSource({ "True, http://www.domain.com/a", //
                    "True, http://www.domain.com/a/", //
                    "True, http://www.domain.com/a/bloh/foo.html", //
                    "True, http://www.domain.com/b", //
                    "True, http://www.domain.com/b/a", //
                    "True, http://www.domain.com/b/a/index.html", //
                    "True, http://www.domain.com/b/b/foo.html", //
                    "True, http://www.domain.com/c", //
                    "True, http://www.domain.com/c/a", //
                    "True, http://www.domain.com/c/a/index.html", //
                    "True, http://www.domain.com/c/b/foo.html", //
                    "True, http://www.domain.com/d", //
                    "True, http://www.domain.com/d/a", //
                    "True, http://www.domain.com/e/a/index.html", //
                    "True, http://www.domain.com/e/d", //
                    "True, http://www.domain.com/e/d/foo.html", //
                    "True, http://www.domain.com/e/doh.html", //
                    "True, http://www.domain.com/f/index.html", //
                    "False, http://www.domain.com/foo/bar/baz.html", //
                    "True, http://www.domain.com/f/" })
    void testNutchCases3(boolean isAllowed, String urlStr) {
        // Run through the Nutch test cases.
        final String nutchRobotsTxt = "User-Agent: Agent1 #foo" + CR //
                        + "Disallow: /a" + CR //
                        + "Disallow: /b/a" + CR //
                        + "#Disallow: /c" + CR //
                        + "" + CR //
                        + "" + CR //
                        + "User-Agent: Agent2 Agent3#foo" + CR + "User-Agent: Agent4" + CR //
                        + "Disallow: /d" + CR //
                        + "Disallow: /e/d/" + CR //
                        + "" + CR //
                        + "User-Agent: *" + CR //
                        + "Disallow: /foo/bar/" + CR;

        BaseRobotRules rules = createRobotRules("Agent5", nutchRobotsTxt);
        assertEquals(isAllowed, rules.isAllowed(urlStr));
    }

    @Test
    void testHtmlMarkupInRobotsTxt() {
        final String htmlRobotsTxt = "<!DOCTYPE HTML PUBLIC \"-//W3C//DTD HTML 3.2 Final//EN\"><HTML>\n" //
                        + "<HEAD>\n" //
                        + "<TITLE>/robots.txt</TITLE>\n" //
                        + "</HEAD>\n" //
                        + "<BODY>\n" //
                        + "User-agent: mybot<BR>\n" //
                        + "Disallow: <BR>\n" //
                        + "Crawl-Delay: 10<BR>\n" //
                        + "\n" + "User-agent: *<BR>\n" //
                        + "Disallow: /<BR>\n" //
                        + "Crawl-Delay: 30<BR>\n" //
                        + "\n" //
                        + "</BODY>\n" //
                        + "</HTML>\n";

        BaseRobotRules rules;

        rules = createRobotRules("mybot", htmlRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/index.html"));
        assertEquals(10000, rules.getCrawlDelay());

        rules = createRobotRules("bogusbot", htmlRobotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertEquals(30000, rules.getCrawlDelay());
    }

    @Test
    void testIgnoreOfHtml() {
        final String htmlFile = "<HTML><HEAD><TITLE>Site under Maintenance</TITLE></HTML>";

        BaseRobotRules rules = createRobotRules("anybot", htmlFile.getBytes(US_ASCII));
        assertTrue(rules.isAllowed("http://www.domain.com/"));
        assertFalse(rules.isDeferVisits());
    }

    @Test
    void testHeritrixCases() {
        final String heritrixRobotsTxt = "User-agent: *\n" //
                        + "Disallow: /cgi-bin/\n" //
                        + "Disallow: /details/software\n" //
                        + "\n" //
                        + "User-agent: denybot\n" //
                        + "Disallow: /\n" //
                        + "\n" //
                        + "User-agent: allowbot1\n" //
                        + "Disallow: \n" //
                        + "\n" //
                        + "User-agent: allowbot2\n" //
                        + "Disallow: /foo\n" //
                        + "Allow: /\n" //
                        + "\n" //
                        + "User-agent: delaybot\n" //
                        + "Disallow: /\n" //
                        + "Crawl-Delay: 20\n" //
                        + "Allow: /images/\n";

        BaseRobotRules rules;
        rules = createRobotRules("Mozilla allowbot1 99.9", heritrixRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/path"));
        assertTrue(rules.isAllowed("http://www.domain.com/"));

        rules = createRobotRules("Mozilla allowbot2 99.9", heritrixRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/path"));
        assertTrue(rules.isAllowed("http://www.domain.com/"));
        assertFalse(rules.isAllowed("http://www.domain.com/foo"));

        rules = createRobotRules("Mozilla denybot 99.9", heritrixRobotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/path"));
        assertFalse(rules.isAllowed("http://www.domain.com/"));
        assertEquals(BaseRobotRules.UNSET_CRAWL_DELAY, rules.getCrawlDelay());

        rules = createRobotRules("Mozilla anonbot 99.9", heritrixRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/path"));
        assertFalse(rules.isAllowed("http://www.domain.com/cgi-bin/foo.pl"));

        rules = createRobotRules("Mozilla delaybot 99.9", heritrixRobotsTxt);
        assertEquals(20000, rules.getCrawlDelay());
    }

    @Test
    void testCaseSensitivePaths() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /AnyPage.html" + CRLF //
                        + "Allow: /somepage.html" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/AnyPage.html"));
        assertFalse(rules.isAllowed("http://www.domain.com/anypage.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/somepage.html"));
        assertFalse(rules.isAllowed("http://www.domain.com/SomePage.html"));
    }

    @Test
    void testEmptyDisallow() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow:";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testEmptyAllow() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Allow:";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testEmptyDisallowLowestPrecedence() {
        String robotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /disallowed/" + CRLF //
                        + "Allow: /allowed/" + CRLF //
                        + "Disallow: ";

        BaseRobotRules rules = createRobotRules("anybot", robotsTxt);
        assertTrue(rules.isAllowed("http://www.example.com/"));
        assertTrue(rules.isAllowed("http://www.example.com/anypage.html"));
        assertFalse(rules.isAllowed("http://www.example.com/disallowed/index.html"));
        assertTrue(rules.isAllowed("http://www.example.com/allowed/index.html"));

        // with merged groups
        robotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /disallowed/" + CRLF //
                        + "Allow: /allowed/" + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow: ";

        rules = createRobotRules("anybot", robotsTxt);
        assertTrue(rules.isAllowed("http://www.example.com/"));
        assertTrue(rules.isAllowed("http://www.example.com/anypage.html"));
        assertFalse(rules.isAllowed("http://www.example.com/disallowed/index.html"));
        assertTrue(rules.isAllowed("http://www.example.com/allowed/index.html"));
    }

    @Test
    void testMultiWildcard() {
        // Make sure we only take the first wildcard entry.
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testMultiMatches() {
        // Make sure we only take the first record that matches.
        final String simpleRobotsTxt = "User-agent: crawlerbot" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /" + CRLF //
                        + CRLF //
                        + "User-agent: crawler" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("crawlerbot", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testMultiAgentNames() {
        // When there are more than one agent name on a line.
        final String simpleRobotsTxt = "User-agent: crawler1 crawler2" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /";

        BaseRobotRules rules = createRobotRules("crawler2", simpleRobotsTxt, false);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testMultiWordAgentName() {
        // When the user agent name has a space in it.
        final String simpleRobotsTxt = "User-agent: Download Ninja" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /";

        BaseRobotRules rules = createRobotRules("Download Ninja", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testAgentTokenMatch() {
        // The user-agent token should be matched until the first non-token
        // character,
        // see https://github.com/google/robotstxt/issues/56
        final String simpleRobotsTxt1 = "User-agent: foo/1.2" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /";
        final String simpleRobotsTxt2 = "User-agent: foo bar" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /";

        BaseRobotRules rules = createRobotRules("foo", simpleRobotsTxt1, true);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));

        rules = createRobotRules("foo", simpleRobotsTxt2, true);
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));
        assertTrue(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testUnsupportedFields() {
        // When we have a new field type that we don't know about.
        final String simpleRobotsTxt = "User-agent: crawler1" + CRLF //
                        + "Disallow: /index.html" + CRLF //
                        + "Allow: /" + CRLF //
                        + "newfield: 234" + CRLF //
                        + "User-agent: crawler2" + CRLF //
                        + "Disallow: /";

        BaseRobotRules rules = createRobotRules("crawler2", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/anypage.html"));
    }

    @Test
    void testAcapFields() {
        final String robotsTxt = "acap-crawler: *" + CRLF //
                        + "acap-disallow-crawl: /ultima_ora/";

        SimpleRobotRulesParser parser = new SimpleRobotRulesParser();
        parser.parseContent("url", robotsTxt.getBytes(UTF_8), "text/plain", "foobot");
        assertEquals(0, parser.getNumWarnings());
    }

    @Test
    void testStatusCodeCreation() {
        BaseRobotRules rules;

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        rules = robotParser.failedFetch(HttpURLConnection.HTTP_UNAVAILABLE);
        assertTrue(rules.isDeferVisits());
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));

        rules = robotParser.failedFetch(HttpURLConnection.HTTP_MOVED_PERM);
        assertTrue(rules.isDeferVisits());
        assertFalse(rules.isAllowed("http://www.domain.com/index.html"));

        // All 4xx status codes should result in open access (ala Google)
        // SC_FORBIDDEN
        // SC_NOT_FOUND
        // SC_GONE
        for (int status = 400; status < 420; status++) {
            rules = robotParser.failedFetch(status);
            assertFalse(rules.isDeferVisits());
            assertTrue(rules.isAllowed("http://www.domain.com/index.html"));
        }

        // Calling failedFetch with a good status code should trigger an
        // exception.
        try {
            robotParser.failedFetch(HttpURLConnection.HTTP_OK);
            fail("Should have thrown an exception");
        } catch (Exception e) {
            // valid
        }
    }

    @Test
    void testCrawlDelay() {
        final String delayRules1RobotsTxt = "User-agent: bixo" + CR //
                        + "Crawl-delay: 10" + CR //
                        + "User-agent: foobot" + CR //
                        + "Crawl-delay: 20" + CR //
                        + "User-agent: *" + CR //
                        + "Disallow:/baz" + CR;

        BaseRobotRules rules = createRobotRules("bixo", delayRules1RobotsTxt);
        long crawlDelay = rules.getCrawlDelay();
        assertEquals(10000, crawlDelay, "testing crawl delay for agent bixo - rule 1");

        final String delayRules2RobotsTxt = "User-agent: foobot" + CR //
                        + "Crawl-delay: 20" + CR //
                        + "User-agent: *" + CR //
                        + "Disallow:/baz" + CR;

        rules = createRobotRules("bixo", delayRules2RobotsTxt);
        crawlDelay = rules.getCrawlDelay();
        assertEquals(BaseRobotRules.UNSET_CRAWL_DELAY, crawlDelay, "testing crawl delay for agent bixo - rule 2");
    }

    @Test
    void testBigCrawlDelay() {
        final String robotsTxt = "User-agent: *" + CR //
                        + "Crawl-delay: 3600" + CR //
                        + "Disallow:" + CR;

        BaseRobotRules rules = createRobotRules("bixo", robotsTxt);
        assertFalse(rules.isAllowed("http://www.domain.com/"), "disallow all if huge crawl delay");
    }

    @Test
    void testBrokenKrugleRobotsTxtFile() {
        final String krugleRobotsTxt = "User-agent: *" + CR //
                        + "Disallow: /maintenance.html" + CR //
                        + "Disallow: /perl/" + CR //
                        + "Disallow: /cgi-bin/" + CR //
                        + "Disallow: /examples/" + CR //
                        + "Crawl-delay: 3" + CR //
                        + CR //
                        + "User-agent: googlebot" + CR //
                        + "Crawl-delay: 1" + CR //
                        + CR //
                        + "User-agent: qihoobot" + CR //
                        + "Disallow: /";

        // Note: In compliance with RFC 9309, for Googlebot a specific
        // Crawl-delay is set. However, Googlebot is not allowed to crawl any
        // page (same as qihoobot).
        BaseRobotRules rules = createRobotRules("googlebot/2.1", krugleRobotsTxt, false);
        assertEquals(1000L, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("http://www.krugle.com/examples/index.html"));
        assertFalse(rules.isAllowed("http://www.krugle.com/"));

        rules = createRobotRules("googlebot", krugleRobotsTxt, true);
        assertEquals(1000L, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("http://www.krugle.com/examples/index.html"));
        assertFalse(rules.isAllowed("http://www.krugle.com/"));

        rules = createRobotRules("qihoobot", krugleRobotsTxt, true);
        assertEquals(BaseRobotRules.UNSET_CRAWL_DELAY, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("http://www.krugle.com/examples/index.html"));
        assertFalse(rules.isAllowed("http://www.krugle.com/"));

        rules = createRobotRules("anybot", krugleRobotsTxt, true);
        assertEquals(3000L, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("http://www.krugle.com/examples/index.html"));
        assertTrue(rules.isAllowed("http://www.krugle.com/"));
    }

    /** Test selection of Crawl-delay directives in robots.txt (see #114) */
    @Test
    void testSelectCrawlDelayGroup() {
        final String robotsTxt = "User-Agent: bingbot" + CRLF //
                        + "Crawl-delay: 1" + CRLF + CRLF //
                        + "User-Agent: msnbot" + CRLF //
                        + "Crawl-delay: 2" + CRLF + CRLF //
                        + "User-Agent: pinterestbot" + CRLF //
                        + "Crawl-delay: 0.2" + CRLF + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /login" + CRLF //
                        + "Sitemap: http://www.example.com/sitemap.xml" + CRLF //
                        + "Disallow: /assets/";

        // test for specific Crawl-delay values but same set of rules
        Map<String, Long> expectedCrawlDelays = Map.of("bingbot", 1000L, "msnbot", 2000L, "anybot", BaseRobotRules.UNSET_CRAWL_DELAY);
        List<String> sitemaps = List.of("http://www.example.com/sitemap.xml");
        for (Entry<String, Long> e : expectedCrawlDelays.entrySet()) {
            BaseRobotRules rules = createRobotRules(e.getKey(), robotsTxt);
            assertEquals(e.getValue(), rules.getCrawlDelay(), "Crawl-delay for " + e.getKey() + " = " + e.getValue());
            assertFalse(rules.isAllowed("http://www.example.com/login"), "Disallow path /login for all agents");
            assertFalse(rules.isAllowed("http://www.example.com/assets/"), "Disallow path /assets for all agents");
            assertTrue(rules.isAllowed("http://www.example.com/"), "Implicitly allowed");
            assertEquals(sitemaps, rules.getSitemaps());
        }
    }

    @Test
    void testRobotsWithUTF8BOM() throws Exception {
        BaseRobotRules rules = createRobotRules("foobot", readFile("/robots/robots-with-utf8-bom.txt"));
        assertFalse(rules.isAllowed("http://www.domain.com/profile"), "Disallow match against *");
    }

    @Test
    void testRobotsWithUTF16LEBOM() throws Exception {
        BaseRobotRules rules = createRobotRules("foobot", readFile("/robots/robots-with-utf16le-bom.txt"));
        assertFalse(rules.isAllowed("http://www.domain.com/profile"), "Disallow match against *");
    }

    @Test
    void testRobotsWithUTF16BEBOM() throws Exception {
        BaseRobotRules rules = createRobotRules("foobot", readFile("/robots/robots-with-utf16be-bom.txt"));
        assertFalse(rules.isAllowed("http://www.domain.com/profile"), "Disallow match against *");
    }

    @Test
    void testFloatingPointCrawlDelay() {
        final String robotsTxt = "User-agent: *" + CR //
                        + "Crawl-delay: 0.5" + CR //
                        + "Disallow:" + CR;

        BaseRobotRules rules = createRobotRules("bixo", robotsTxt);
        assertEquals(500, rules.getCrawlDelay());
    }

    @Test
    void testIgnoringHost() throws Exception {
        BaseRobotRules rules = createRobotRules("foobot", readFile("/robots/www.flot.com-robots.txt"));
        assertFalse(rules.isAllowed("http://www.flot.com/img/"), "Disallow img directory");
    }

    @Test
    void testDirectiveTypos() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/directive-typos-robots.txt"));
        assertFalse(rules.isAllowed("http://domain.com/desallow/"), "desallow");
        assertFalse(rules.isAllowed("http://domain.com/dissalow/"), "dissalow");

        rules = createRobotRules("bot2", readFile("/robots/directive-typos-robots.txt"));
        assertFalse(rules.isAllowed("http://domain.com/useragent/"), "useragent");

        rules = createRobotRules("bot3", readFile("/robots/directive-typos-robots.txt"));
        assertFalse(rules.isAllowed("http://domain.com/useg-agent/"), "useg-agent");

        rules = createRobotRules("bot4", readFile("/robots/directive-typos-robots.txt"));
        assertFalse(rules.isAllowed("http://domain.com/useragent-no-colon/"), "useragent-no-colon");
    }

    @Test
    void testFormatErrors() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/format-errors-robots.txt"));
        assertFalse(rules.isAllowed("http://domain.com/whitespace-before-colon/"), "whitespace-before-colon");
        assertFalse(rules.isAllowed("http://domain.com/no-colon/"), "no-colon");

        rules = createRobotRules("bot2", readFile("/robots/format-errors-robots.txt"));
        assertFalse(rules.isAllowed("http://domain.com/no-colon-useragent/"), "no-colon-useragent");

        rules = createRobotRules("bot3", readFile("/robots/format-errors-robots.txt"));
        assertTrue(rules.isAllowed("http://domain.com/whitespace-before-colon/"), "whitespace-before-colon");
    }

    // See http://www.conman.org/people/spc/robots2.html
    @Test
    void testExtendedStandard() throws Exception {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.parseContent(FAKE_ROBOTS_URL, readFile("/robots/extended-standard-robots.txt"), "text/plain", "foobot");
        assertEquals(0, robotParser.getNumWarnings(), "Zero warnings with expended directives");
    }

    @Test
    void testSitemap() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/sitemap-robots.txt"));
        assertEquals(3, rules.getSitemaps().size(), "Found sitemap");
        // check that the last one is not lowercase only
        String url = rules.getSitemaps().get(2);
        boolean lowercased = url.equals(url.toLowerCase(Locale.ROOT));
        assertFalse(lowercased, "Sitemap case check");
    }

    @Test
    void testSitemapUrlWithoutDirective() {
        // a line holding only the URL of a sitemap keeps its scheme
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow:" + CRLF //
                        + "https://www.example.com/sitemap.xml" + CRLF //
                        + "http://www.example.com/sitemap2.xml";

        BaseRobotRules rules = createRobotRules("bot1", simpleRobotsTxt);
        assertEquals(Arrays.asList("https://www.example.com/sitemap.xml", "http://www.example.com/sitemap2.xml"), rules.getSitemaps());
    }

    @Test
    void testRelativeSitemap() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/relative-sitemap-robots.txt"));
        assertEquals(1, rules.getSitemaps().size(), "Found sitemap");
    }

    @Test
    void testSitemapInvalidBaseUrl() {
        // test https://github.com/crawler-commons/crawler-commons/issues/240
        // - should handle absolute sitemap URL even if base URL isn't valid

        final String simpleRobotsTxt = "Sitemap: https://www.example.com/sitemap.xml";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        BaseRobotRules rules = robotParser.parseContent("example.com", simpleRobotsTxt.getBytes(UTF_8), "text/plain", "a");

        assertEquals(1, rules.getSitemaps().size());
        assertEquals("https://www.example.com/sitemap.xml", rules.getSitemaps().get(0));
        assertEquals(1, rules.getSitemaps().size(), "Found sitemap");
    }

    @Test
    void testSitemapDedup() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/sitemap-robots-dedup.txt"));
        assertEquals(1, rules.getSitemaps().size(), "Sitemaps deduped");
    }

    @Test
    void testManyUserAgents() throws Exception {
        BaseRobotRules rules = createRobotRules("wget", readFile("/robots/many-user-agents.txt"));
        assertFalse(rules.isAllowed("http://domain.com/"), "many-user-agents");

        rules = createRobotRules("mysuperlongbotnamethatmatchesnothing", readFile("/robots/many-user-agents.txt"));
        assertTrue(rules.isAllowed("http://domain.com/"), "many-user-agents");
        assertFalse(rules.isAllowed("http://domain.com/bot-trap/"), "many-user-agents");
    }

    @Test
    void testManyUserAgentsMergeRules() throws Exception {
        BaseRobotRules rules = createRobotRules("wget", readFile("/robots/merge-rules.txt"));
        assertTrue(rules.isAllowed("http://domain.com/foo/bar/bar.txt"), "merge-rules");
        assertFalse(rules.isAllowed("http://domain.com/tmp/bar/bar.txt"), "merge-rules");
        assertTrue(rules.isAllowed("http://domain.com/chk/bar/bar.txt"), "merge-rules");
    }

    @Test
    void testPrecedenceOfRules() throws Exception {
        BaseRobotRules rules = createRobotRules("wget", readFile("/robots/precedence-of-rules.txt"));

        assertTrue(rules.isAllowed("http://domain.com/"), "precedence-of-rules");
        assertTrue(rules.isAllowed("http://domain.com/foo/bar"), "precedence-of-rules");
        assertFalse(rules.isAllowed("http://domain.com/bar/foo"), "precedence-of-rules");

        rules = createRobotRules("testy", readFile("/robots/precedence-of-rules.txt"));

        assertTrue(rules.isAllowed("http://domain.com/"), "precedence-of-rules");
        assertTrue(rules.isAllowed("http://domain.com/foo/bar"), "precedence-of-rules");
        assertFalse(rules.isAllowed("http://domain.com/foo/blue"), "precedence-of-rules");
        assertFalse(rules.isAllowed("http://domain.com/foo/"), "precedence-of-rules");
        assertFalse(rules.isAllowed("http://domain.com/foo/tar"), "precedence-of-rules");
    }

    @Test
    void testMalformedPathInRobotsFile() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/malformed-path.txt"));
        assertFalse(rules.isAllowed("http://en.wikipedia.org/wiki/Wikipedia_talk:Mediation_Committee/"), "Disallowed URL");
        assertTrue(rules.isAllowed("http://en.wikipedia.org/wiki/"), "Regular URL");
    }

    @Test
    void testDOSlineEndings() throws Exception {
        BaseRobotRules rules = createRobotRules("bot1", readFile("/robots/dos-line-endings.txt"));
        assertTrue(rules.isAllowed("http://ford.com/"), "Allowed URL");
        assertEquals(1000L, rules.getCrawlDelay());
    }

    @Test
    void testAmazonRobotsWithWildcards() throws Exception {
        BaseRobotRules rules = createRobotRules("anybot", readFile("/robots/wildcards.txt"));
        assertFalse(rules.isAllowed("http://www.fict.com/wishlist/bogus"));
        assertTrue(rules.isAllowed("http://www.fict.com/wishlist/universal/page"));
        assertFalse(rules.isAllowed("http://www.fict.com/anydirectoryhere/gcrnsts"));
    }

    @Test
    void testAllowBeforeDisallow() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /fish" + CRLF //
                        + "Allow: /fish" + CRLF;

        BaseRobotRules rules = createRobotRules("anybot", simpleRobotsTxt);

        assertTrue(rules.isAllowed("http://www.fict.com/fish"));
    }

    @Test
    void testSpacesInMultipleUserAgentNames() {
        final String simpleRobotsTxt = "User-agent: One, Two, Three" + CRLF //
                        + "Disallow: /" + CRLF //
                        + "" + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF;

        BaseRobotRules rules = createRobotRules("One", simpleRobotsTxt);
        assertFalse(rules.isAllowed("http://www.fict.com/fish"));

        rules = createRobotRules("Two", simpleRobotsTxt, false);
        assertFalse(rules.isAllowed("http://www.fict.com/fish"));

        rules = createRobotRules("Three", simpleRobotsTxt, false);
        assertFalse(rules.isAllowed("http://www.fict.com/fish"));

        rules = createRobotRules("anybot", simpleRobotsTxt);
        assertTrue(rules.isAllowed("http://www.fict.com/fish"));
    }

    @Test
    void testMatchingOfUserAgentNamesIndependentFromSequentialOrder() {
        String url = "https://example.com/foo/bar";

        /*
         * URL is allowed for "crawler" but disallowed for "crawlerbot"
         * independent from sequential ordering of rules
         */

        String robotsTxtBlock1 = "User-agent: crawlerbot\n" //
                        + "Disallow: /foo/bar\n";
        String robotsTxtBlock2 = "User-agent: crawler\n" //
                        + "Allow: /foo/bar\n";

        String[] robotsTxts = new String[2];
        robotsTxts[0] = robotsTxtBlock1 + "\n" + robotsTxtBlock2;
        robotsTxts[1] = robotsTxtBlock2 + "\n" + robotsTxtBlock1;

        BaseRobotRules rules;
        for (String robotsTxt : robotsTxts) {
            rules = createRobotRules("crawlerbot", robotsTxt, true);
            assertFalse(rules.isAllowed(url));
            rules = createRobotRules("crawler", robotsTxt, true);
            assertTrue(rules.isAllowed(url));
        }
    }

    /**
     * The deprecated parseContent(..., String robotNames) follows
     * {@link SimpleRobotRulesParser#setExactUserAgentMatching(boolean)}, see
     * #625
     */
    @Test
    @SuppressWarnings("deprecation")
    void testDeprecatedParseContentFollowsUserAgentMatchingMode() {
        String robotsTxt = "User-agent: crawlerbot\n" //
                        + "Disallow: /\n";
        String robotName = "Mozilla Crawlerbot-super 1.0";

        // default: exact matching, "crawlerbot" does not match
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        BaseRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", robotName);
        assertTrue(rules.isAllowed("http://www.fict.com/"));

        // prefix matching: "crawlerbot" is a prefix of "crawlerbot-super"
        robotParser.setExactUserAgentMatching(false);
        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", robotName);
        assertFalse(rules.isAllowed("http://www.fict.com/"));
    }

    @Test
    void testMatchingUserAgentNamesHttpHeader() {
        /*
         * Tests examples from #192 - matching user-agent directives containing
         * the strings sent by the crawler in the <i>User-Agent</i> HTTP request
         * header.
         */
        String url = "http://example.org/";
        String robotsTxt = "User-agent: Mozilla/5.0 (compatible; Butterfly/1.0; +http://labs.topsy.com/butterfly/) Gecko/2009032608 Firefox/3.0.8" + LF //
                        + "Disallow: /";
        BaseRobotRules rules;

        // exact user-agent matching: rule does not apply
        String robot = "butterfly";
        rules = createRobotRules(robot, robotsTxt, true);
        assertTrue(rules.isAllowed(url));

        // prefix user-agent matching: rule does not apply anyway because
        // "butterfly/1.0" (from robots.txt) is not a prefix of butterfly (from
        // configuration / API call)
        rules = createRobotRules(robot, robotsTxt, false);
        assertTrue(rules.isAllowed(url));

        // prefix user-agent matching: user-agent is matched if a token expected
        // in the user-agent line is included literally (but lower-case)
        String[] butterflyRobots = { "butterfly", "butterfly/1.0", "butterfly/1.0;" };
        rules = createRobotRules(butterflyRobots, robotsTxt, false);
        assertFalse(rules.isAllowed(url));

        // exact user-agent matching: user-agent is matched if the entire
        // user-agent line is passed as one robot name (lower-case)
        String[] butterflyRobotsFullList = { "butterfly", "butterfly/1.0", "mozilla/5.0 (compatible; butterfly/1.0; +http://labs.topsy.com/butterfly/) gecko/2009032608 firefox/3.0.8" };
        rules = createRobotRules(butterflyRobotsFullList, robotsTxt, true);
        assertFalse(rules.isAllowed(url));

        // exact user-agent matching: different user-agents which share only one
        // token (here "mozilla/5.0" or "(compatible;" are not matched
        String[] myRobots = { "mybot", "mybot/1.0", "mozilla/5.0 (compatible; mybot/1.0)" };
        rules = createRobotRules(myRobots, robotsTxt, true);
        assertTrue(rules.isAllowed(url));
    }

    // https://github.com/crawler-commons/crawler-commons/issues/112
    @Test
    void testSitemapAtEndOfFile() {
        final String simpleRobotsTxt = "User-agent: a" + CRLF //
                        + "Disallow: /content/dam/" + CRLF //
                        + CRLF //
                        + "User-agent: b" + CRLF //
                        + "Disallow: /content/dam/" + CRLF //
                        + CRLF //
                        + "User-agent: c" + CRLF //
                        + "Disallow: /content/dam/" + CRLF //
                        + CRLF + CRLF //
                        + "Sitemap: https://wwwfoocom/sitemapxml";

        BaseRobotRules rules = createRobotRules("a", simpleRobotsTxt);
        assertEquals(1, rules.getSitemaps().size());
        assertEquals("https://wwwfoocom/sitemapxml", rules.getSitemaps().get(0));
    }

    @Test
    void testOverrideUserAgentMatcher() {
        BaseRobotsParser myRobotsParser = new SimpleRobotRulesParser() {
            @Override
            protected boolean userAgentProductTokenPartialMatch(String userAgent, Collection<String> targetTokens) {
                return userAgent.toLowerCase(Locale.ROOT).contains("go!zilla");
            }
        };
        final String robotsTxt = "User-agent: Go!zilla/2.0" + CRLF //
                        + "Allow: /gozilla/" + CRLF //
                        + "Disallow: /";
        BaseRobotRules rules = myRobotsParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", List.of("go!zilla"));
        assertTrue(rules.isAllowed("https://example.org/gozilla/page.html"));
        assertFalse(rules.isAllowed("https://example.org/other/page.html"));
    }

    @Test
    void testExamplesRobotsTxtRFC9309() throws Exception {
        byte[] robotstxt = readFile("/robots/rfc9309-example-simple-robots.txt");

        BaseRobotRules rules = createRobotRules("foobot", robotstxt);
        assertEquals(3, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/example/page.html"));
        assertTrue(rules.isAllowed("https://example.org/example/allowed.gif"));
        assertFalse(rules.isAllowed("https://example.org/"));
        assertFalse(rules.isAllowed("https://example.org/path/index.html"));

        rules = createRobotRules("barbot", robotstxt);
        assertEquals(1, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/"));
        assertFalse(rules.isAllowed("https://example.org/example/page.html"));
        rules = createRobotRules("bazbot", robotstxt);
        assertEquals(1, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/"));
        assertFalse(rules.isAllowed("https://example.org/example/page.html"));

        rules = createRobotRules("quxbot", robotstxt);
        assertEquals(0, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/"));
        assertTrue(rules.isAllowed("https://example.org/example/page.html"));

        rules = createRobotRules("anyotherbot", robotstxt);
        assertEquals(3, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/publications/doc1.html"));
        assertFalse(rules.isAllowed("https://example.org/example/page.html"));
        assertFalse(rules.isAllowed("https://example.org/example.gif"));
        assertTrue(rules.isAllowed("https://example.org/"), "implicitly allowed");

        robotstxt = readFile("/robots/rfc9309-example-longest-match-robots.txt");
        rules = createRobotRules("foobot", robotstxt);
        assertTrue(rules.isAllowed("https://example.org/example/page/"));
        assertTrue(rules.isAllowed("https://example.org/example/page/index.html"));
        assertFalse(rules.isAllowed("https://example.org/example/page/disallowed.gif"));
        assertTrue(rules.isAllowed("https://example.org/"), "implicitly allowed");

        robotstxt = readFile("/robots/rfc9309-example-rule-group-merging.txt");
        rules = createRobotRules("examplebot", robotstxt);
        assertEquals(3, ((SimpleRobotRules) rules).getRobotRules().size());
        assertFalse(rules.isAllowed("https://example.org/foo"));
        assertFalse(rules.isAllowed("https://example.org/bar"));
        assertFalse(rules.isAllowed("https://example.org/baz"));
        assertTrue(rules.isAllowed("https://example.org/"), "implicitly allowed");

        rules = createRobotRules("anyotherbot", robotstxt);
        assertEquals(2, ((SimpleRobotRules) rules).getRobotRules().size());
        assertFalse(rules.isAllowed("https://example.org/foo"));
        assertFalse(rules.isAllowed("https://example.org/bar"));
        assertTrue(rules.isAllowed("https://example.org/baz"));
        assertTrue(rules.isAllowed("https://example.org/"), "implicitly allowed");

        rules = createRobotRules("bazbot", robotstxt);
        assertEquals(1, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/foo"));
        assertTrue(rules.isAllowed("https://example.org/bar"));
        assertFalse(rules.isAllowed("https://example.org/baz"));
        assertTrue(rules.isAllowed("https://example.org/"), "implicitly allowed");
    }

    @Test
    void testAPIemptyUserAgentList() {
        final String simpleRobotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /allowed/" + CRLF //
                        + "Disallow: /" + CRLF //
                        + "User-agent: allowedbot" + CRLF //
                        + "Allow: /";

        /*
         * verify that the wildcard user-agent rules are selected if an empty
         * list of user-agents is passed
         */
        BaseRobotRules rules = createRobotRules(Set.of(), simpleRobotsTxt, true);
        assertTrue(rules.isAllowed("https://www.example.com/allowed/page.html"));
        assertFalse(rules.isAllowed("https://www.example.com/"));

        rules = createRobotRules(Set.of("anybot"), simpleRobotsTxt, true);
        assertTrue(rules.isAllowed("https://www.example.com/allowed/page.html"));
        assertFalse(rules.isAllowed("https://www.example.com/"));

        rules = createRobotRules(Set.of("allowedbot"), simpleRobotsTxt, true);
        assertTrue(rules.isAllowed("https://www.example.com/"));
    }

    @Test
    void testAPIsanitizeUserAgentList() throws Exception {
        byte[] robotstxt = readFile("/robots/rfc9309-example-simple-robots.txt");

        // verify that an exception is thrown if the provided user-agent tokens
        // include a invalid elements
        assertThrows(IllegalArgumentException.class, () -> createRobotRules(Set.of("FOOBOT"), robotstxt, true));
        assertThrows(IllegalArgumentException.class, () -> createRobotRules(Set.of("*"), robotstxt, true));

        Collection<String> robotNames = SimpleRobotRulesParser.sanitizeRobotNames(Set.of("FOOBOT", "*"));
        BaseRobotRules rules = createRobotRules(robotNames, robotstxt, true);
        assertEquals(3, ((SimpleRobotRules) rules).getRobotRules().size());
        assertTrue(rules.isAllowed("https://example.org/example/page.html"));
        assertTrue(rules.isAllowed("https://example.org/example/allowed.gif"));
        assertFalse(rules.isAllowed("https://example.org/"));
        assertFalse(rules.isAllowed("https://example.org/path/index.html"));
    }

    @Test
    void testMatchedWildcard() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "User-agent: anybot" + CRLF //
                        + "Disallow: /search";

        BaseRobotRules rules1 = createRobotRules("foobot", robotsTxt);
        BaseRobotRules rules2 = createRobotRules("anybot", robotsTxt);

        assertTrue(rules1.isMatchedWildcard());
        assertFalse(rules2.isMatchedWildcard());
        assertTrue(rules1.isAllowed("https://www.example.com/search"));
        assertFalse(rules2.isAllowed("https://www.example.com/search"));
        assertTrue(rules1.isAllowed("https://www.example.com/home"));
        assertTrue(rules2.isAllowed("https://www.example.com/home"));
    }

    // --- Robots.txt extension API tests ---

    @Test
    void testExtensionLlmPolicyEnabled() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "LLM-Policy: /llms.txt" + CRLF //
                        + "Sitemap: /sitemap.xml";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.LLM_POLICY);
        assertNotNull(data, "LLM-Policy extension data should be present");
        assertEquals(1, data.getValues().size());
        assertEquals("/llms.txt", data.getValues().get(0));
        assertEquals(0, robotParser.getNumWarnings(), "No warnings expected when extension is enabled");
        assertTrue(rules.isAllowed("http://domain.com/anypage.html"));
    }

    @Test
    void testExtensionLlmPolicyDisabled() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "LLM-Policy: /llms.txt";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        assertNull(rules.getExtensionData(RobotsExtension.LLM_POLICY), "LLM-Policy should not be stored when not enabled");
        assertTrue(rules.getExtensions().isEmpty());
        assertEquals(1, robotParser.getNumWarnings(), "Warning expected for unrecognized directive");
    }

    @Test
    void testExtensionGlobalNotScopedToGroup() {
        final String robotsTxt = "User-agent: mybot" + CRLF //
                        + "Disallow: /private/" + CRLF //
                        + "LLM-Policy: /llms.txt" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Allow: /";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.LLM_POLICY);
        assertNotNull(data, "Global extension should be captured regardless of user-agent matching");
        assertEquals("/llms.txt", data.getValues().get(0));
    }

    @Test
    void testExtensionPerGroupOnlyWhenMatched() {
        final String robotsTxt = "User-agent: mybot" + CRLF //
                        + "Disallow: /private/" + CRLF //
                        + "Request-rate: 10/1m" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Allow: /";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.REQUEST_RATE);

        // Parse as "otherbot" which matches only the wildcard group
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("otherbot"));
        assertNull(rules.getExtensionData(RobotsExtension.REQUEST_RATE),
                        "Per-group extension should not be captured for unmatched group");

        // Parse as "mybot" which matches the specific group
        SimpleRobotRules rules2 = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));
        RobotsExtensionData data = rules2.getExtensionData(RobotsExtension.REQUEST_RATE);
        assertNotNull(data, "Per-group extension should be captured for matched group");
        assertEquals("10/1m", data.getValues().get(0));
    }

    /**
     * Test the combination of merging rule groups and the Crawl-delay extension.
     *
     * @throws Exception
     */
    @Test
    void testCrawlDelayGroupMerging() throws Exception {
        byte[] robotstxt = readFile("/robots/crawl-delay-group-merging.txt");

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();

        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("mybot"));
        assertEquals(10000, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("https://example.com/private/"), "explicitely disallowed");
        assertTrue(rules.isAllowed("https://example.com/login/"), "implicitely allowed");
        assertTrue(rules.isAllowed("https://example.com/"), "implicitely allowed");

        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("yourbot"));
        assertEquals(Long.MIN_VALUE, rules.getCrawlDelay()); // not defined
        assertFalse(rules.isAllowed("https://example.com/private/"), "explicitely disallowed");
        assertFalse(rules.isAllowed("https://example.com/login/"), "explicitely disallowed");
        assertTrue(rules.isAllowed("https://example.com/"), "implicitely allowed");

        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("anyotherbot"));
        assertEquals(30000, rules.getCrawlDelay());
        assertTrue(rules.isAllowed("https://example.com/private/"), "implicitely allowed");
        assertTrue(rules.isAllowed("https://example.com/login/"), "implicitely allowed");
        assertTrue(rules.isAllowed("https://example.com/"), "explicitely allowed");
    }

    @Test
    void testExtensionsGroupMerging() throws Exception {
        byte[] robotstxt = readFile("/robots/extensions-group-merging.txt");

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableAllExtensions();

        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("mybot"));
        // TODO: Visit-time leaks from wild-card user-agent, see #590
        // assertEquals(3, rules.getExtensions().size(), "Content-Signal, Request-rate and Clean-param");
        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS);
        assertNotNull(data, "Per-group extension should be captured for matched group");
        assertEquals(List.of("search=yes,ai-train=yes,ai-input=yes"), data.getValues(),
                        "Only the Content-Signal of the matched group, not the one of the superseded wildcard group nor the one outside of any group");
        data = rules.getExtensionData(RobotsExtension.REQUEST_RATE);
        assertNotNull(data, "Per-group extension should be captured for matched group");
        assertEquals("10/1m", data.getValues().get(0));
        data = rules.getExtensionData(RobotsExtension.CLEAN_PARAM);
        assertNotNull(data, "Per-group extension should be captured for matched group");
        assertEquals("utm_source /", data.getValues().get(0));
        assertFalse(rules.isAllowed("https://example.com/private/"), "explicitely disallowed");
        assertFalse(rules.isAllowed("https://example.com/login/"), "explicitely disallowed as part of a rule group");
        assertTrue(rules.isAllowed("https://example.com/"), "implicitely allowed");

        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("yourbot"));
        assertNull(rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS),
                        "Content-Signal is defined in the wildcard group (superseded) and in the mybot group (not matching)");
        assertFalse(rules.isAllowed("https://example.com/private/"), "explicitely disallowed");
        assertFalse(rules.isAllowed("https://example.com/login/"), "explicitely disallowed");
        assertTrue(rules.isAllowed("https://example.com/"), "implicitely allowed");

        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("anyotherbot"));
        assertEquals(3, rules.getExtensions().size(), "Content-Signal, Visit-time and Request-rate");
        data = rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS);
        assertNotNull(data, "Per-group extension of the wildcard group applies if no specific group matches");
        assertEquals("search=yes,ai-train=no", data.getValues().get(0));
        data = rules.getExtensionData(RobotsExtension.VISIT_TIME);
        assertNotNull(data, "Per-group extension should be captured for matched group");
        assertEquals("0600-0845", data.getValues().get(0));
        data = rules.getExtensionData(RobotsExtension.REQUEST_RATE);
        assertNotNull(data, "Per-group extension should be captured for matched group");
        assertEquals("30/1m", data.getValues().get(0));
        assertFalse(rules.isAllowed("https://example.com/private/"), "implicitely disallowed");
        assertFalse(rules.isAllowed("https://example.com/login/"), "implicitely disallowed");
        assertFalse(rules.isAllowed("https://example.com/"), "explicitely disallowed");
        assertTrue(rules.isAllowed("https://example.com/llms.txt"), "explicitely allowed");
    }

    /**
     * The Content-Signal directive (https://contentsignals.org/) is written
     * inside a user-agent group, so it is scoped to that group: a specific
     * group supersedes the wildcard group, and the values of groups not
     * matching the target agent are never visible.
     */
    @Test
    void testContentSignalScopedToMatchingGroup() throws Exception {
        byte[] robotstxt = readFile("/robots/content-signal-groups.txt");

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.CONTENT_SIGNALS);

        // "mybot" has groups of its own: the wildcard group is superseded and
        // the values of the two matching groups are merged (RFC 9309)
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("mybot"));
        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS);
        assertNotNull(data);
        assertEquals(List.of("search=yes,ai-train=yes", "ai-input=yes"), data.getValues(),
                        "Content-Signal values of all groups matching the agent, and of no other group");

        // "otherbot" only sees the Content-Signal of its own group
        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("otherbot"));
        data = rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS);
        assertNotNull(data);
        assertEquals(List.of("search=no,ai-train=no"), data.getValues());

        assertEquals(0, robotParser.getNumWarnings());
    }

    @Test
    void testContentSignalWildcardFallback() throws Exception {
        byte[] robotstxt = readFile("/robots/content-signal-groups.txt");

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.CONTENT_SIGNALS);

        // an agent without a group of its own falls back to the wildcard group
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotstxt, "text/plain", Set.of("somebot"));
        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS);
        assertNotNull(data);
        assertEquals(List.of("search=yes,ai-train=no"), data.getValues());
    }

    /**
     * A Content-Signal line above the first User-agent line is not part of any
     * group and is therefore not collected.
     * 
     * <p>
     * This follows from the way per-group extensions are scoped, and not from
     * a rule of the Content Signals specification: unlike RFC 9309, which
     * requires a rule block to start with a User-agent line, the specification
     * does not state what the scope of a Content-Signal outside of any group
     * is, and there are sites which place the directive at the top of the file
     * with an obviously global intention. Whether such values should be
     * collected separately, so that users can decide how to use them, is still
     * open.
     * </p>
     */
    @Test
    void testContentSignalBeforeFirstGroup() {
        final String robotsTxt = "Content-Signal: ai-train=maybe" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.CONTENT_SIGNALS);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));

        assertNull(rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS),
                        "Content-Signal outside of any user-agent group is not part of any group");
    }

    @Test
    void testContentSignalAliasScoping() {
        // the "content-signals" alias must be scoped in the very same way as
        // the canonical "content-signal" directive name
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Content-Signals: ai-train=no" + CRLF //
                        + "Disallow:" + CRLF //
                        + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "Content-Signals: ai-train=yes" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.CONTENT_SIGNALS);

        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));
        assertEquals(List.of("ai-train=yes"), rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS).getValues());

        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("somebot"));
        assertEquals(List.of("ai-train=no"), rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS).getValues());
    }

    @Test
    void testExtensionPerGroupNotLeakedFromWildcard() {
        // Per-group extension values collected under the wildcard group must
        // not leak into the rules of a specific agent that supersedes the
        // wildcard group (same as the allow/disallow rules and the crawl-delay,
        // which are cleared when the specific group matches).
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Request-rate: 1/10m" + CRLF //
                        + "Disallow: /wild/" + CRLF //
                        + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "Disallow: /bot/";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.REQUEST_RATE);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));

        // sanity: the wildcard rules were cleared in favour of the mybot group
        assertTrue(rules.isAllowed("http://www.example.com/wild/"), "Wildcard disallow rules should be cleared for the matched agent");
        assertFalse(rules.isAllowed("http://www.example.com/bot/"), "The matched agent's own disallow rules should apply");

        // the Request-rate from the wildcard group must not leak into mybot
        assertNull(rules.getExtensionData(RobotsExtension.REQUEST_RATE),
                        "Per-group extension collected under the wildcard group should not leak into the matched agent's rules");
    }

    @Test
    void testExtensionMultipleValues() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "LLM-Policy: /llms.txt" + CRLF //
                        + "LLM-Policy: /ai-policy.txt";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.LLM_POLICY);
        assertNotNull(data);
        assertEquals(2, data.getValues().size());
        assertEquals("/llms.txt", data.getValues().get(0));
        assertEquals("/ai-policy.txt", data.getValues().get(1));
    }

    @Test
    void testEnableAllExtensions() throws Exception {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableAllExtensions();
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL,
                        readFile("/robots/extension-robots.txt"), "text/plain", Set.of("mybot"));

        assertEquals(0, robotParser.getNumWarnings(), "No warnings expected when all extensions are enabled");

        // Global extensions
        RobotsExtensionData llmPolicy = rules.getExtensionData(RobotsExtension.LLM_POLICY);
        assertNotNull(llmPolicy);
        assertEquals("/llms.txt", llmPolicy.getValues().get(0));

        RobotsExtensionData host = rules.getExtensionData(RobotsExtension.HOST);
        assertNotNull(host);
        assertEquals("www.example.com", host.getValues().get(0));

        // Per-group extensions (matched "mybot" group)
        RobotsExtensionData requestRate = rules.getExtensionData(RobotsExtension.REQUEST_RATE);
        assertNotNull(requestRate);
        assertEquals("10/1m", requestRate.getValues().get(0));

        RobotsExtensionData visitTime = rules.getExtensionData(RobotsExtension.VISIT_TIME);
        assertNotNull(visitTime);
        assertEquals("0200-0600", visitTime.getValues().get(0));

        RobotsExtensionData comment = rules.getExtensionData(RobotsExtension.COMMENT);
        assertNotNull(comment);
        assertEquals("only crawl at night", comment.getValues().get(0));

        RobotsExtensionData contentSignals = rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS);
        assertNotNull(contentSignals);
        assertEquals("search=yes,ai-train=yes", contentSignals.getValues().get(0),
                        "Content-Signal of the matched group, not the one of the superseded wildcard group");

        // Core rules still work
        assertFalse(rules.isAllowed("http://domain.com/private/page.html"));
        assertTrue(rules.isAllowed("http://domain.com/public/page.html"));
    }

    @Test
    void testEnableAllExtensionsWildcardAgent() throws Exception {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableAllExtensions();
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL,
                        readFile("/robots/extension-robots.txt"), "text/plain", Set.of());

        // When matching wildcard, per-group extensions from specific groups
        // should NOT be included
        assertNull(rules.getExtensionData(RobotsExtension.VISIT_TIME),
                        "Per-group extensions from non-matching groups should not be present");

        // Global extensions should always be present
        assertNotNull(rules.getExtensionData(RobotsExtension.LLM_POLICY));
        assertNotNull(rules.getExtensionData(RobotsExtension.HOST));

        // The wildcard group applies if no specific group matches
        assertEquals(List.of("search=yes,ai-train=no"), rules.getExtensionData(RobotsExtension.CONTENT_SIGNALS).getValues());
    }

    @Test
    void testExtensionDoesNotAffectCoreRules() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /private/" + CRLF //
                        + "Allow: /private/public.html" + CRLF //
                        + "LLM-Policy: /llms.txt";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        assertFalse(rules.isAllowed("http://domain.com/private/secret.html"));
        assertTrue(rules.isAllowed("http://domain.com/private/public.html"));
        assertTrue(rules.isAllowed("http://domain.com/other.html"));

        assertNotNull(rules.getExtensionData(RobotsExtension.LLM_POLICY));
    }

    @Test
    void testExtensionDataInToString() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "LLM-Policy: /llms.txt";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        String str = rules.toString();
        assertTrue(str.contains("llm-policy"), "toString should include extension directive name");
        assertTrue(str.contains("/llms.txt"), "toString should include extension value");
    }

    @Test
    void testExtensionAsMap() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "LLM-Policy: /llms.txt" + CRLF //
                        + "LLM-Policy: /ai-policy.txt";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.LLM_POLICY);
        assertNotNull(data);
        Map<String, String[]> map = data.asMap();
        assertTrue(map.containsKey("llm-policy"));
        assertArrayEquals(new String[] { "/llms.txt", "/ai-policy.txt" }, map.get("llm-policy"));
    }

    @Test
    void testExtensionCaseInsensitiveDirective() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "llm-policy: /lower.txt" + CRLF //
                        + "LLM-POLICY: /upper.txt" + CRLF //
                        + "Llm-Policy: /mixed.txt";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.LLM_POLICY);
        assertNotNull(data);
        assertEquals(3, data.getValues().size());
    }

    @Test
    void testExtensionNoIndexPerGroup() {
        final String robotsTxt = "User-agent: mybot" + CRLF //
                        + "Disallow: /private/" + CRLF //
                        + "Noindex: /secret/" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Allow: /";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.NO_INDEX);

        // "mybot" matches the specific group
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));
        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.NO_INDEX);
        assertNotNull(data, "Noindex should be captured via alias");
        assertEquals("/secret/", data.getValues().get(0));
    }

    @Test
    void testGetEnabledExtensions() {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        assertTrue(robotParser.getEnabledExtensions().isEmpty());

        robotParser.enableExtension(RobotsExtension.LLM_POLICY);
        assertEquals(1, robotParser.getEnabledExtensions().size());
        assertTrue(robotParser.getEnabledExtensions().contains(RobotsExtension.LLM_POLICY));

        robotParser.enableAllExtensions();
        assertEquals(RobotsExtension.values().length, robotParser.getEnabledExtensions().size());
    }

    @Test
    void testExtensionEqualsAndHashCode() {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "LLM-Policy: /llms.txt";

        SimpleRobotRulesParser parser1 = new SimpleRobotRulesParser();
        parser1.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules1 = parser1.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        SimpleRobotRulesParser parser2 = new SimpleRobotRulesParser();
        parser2.enableExtension(RobotsExtension.LLM_POLICY);
        SimpleRobotRules rules2 = parser2.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        assertEquals(rules1, rules2);
        assertEquals(rules1.hashCode(), rules2.hashCode());

        // Without extensions enabled, rules should differ
        SimpleRobotRulesParser parser3 = new SimpleRobotRulesParser();
        SimpleRobotRules rules3 = parser3.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of());

        assertNotEquals(rules1, rules3);
    }

    @Test
    void testExtendedStandardWithExtensionsEnabled() throws Exception {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableAllExtensions();
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL,
                        readFile("/robots/extended-standard-robots.txt"), "text/plain", Set.of("bot1"));
        assertEquals(0, robotParser.getNumWarnings(), "Zero warnings with extended directives");

        RobotsExtensionData requestRate = rules.getExtensionData(RobotsExtension.REQUEST_RATE);
        assertNotNull(requestRate, "Request-rate should be captured when enabled");
        assertEquals("30/1m", requestRate.getValues().get(0));

        RobotsExtensionData visitTime = rules.getExtensionData(RobotsExtension.VISIT_TIME);
        assertNotNull(visitTime);
        assertEquals("0100-0600", visitTime.getValues().get(0));

        RobotsExtensionData robotVersion = rules.getExtensionData(RobotsExtension.ROBOT_VERSION);
        assertNotNull(robotVersion);
        assertEquals("2.0", robotVersion.getValues().get(0));

        RobotsExtensionData comment = rules.getExtensionData(RobotsExtension.COMMENT);
        assertNotNull(comment);
        assertEquals("This is a comment about bot1", comment.getValues().get(0));
    }

    @Test
    void testGetNumWarningsBeforeParse() {
        // getNumWarnings() must not throw a NullPointerException when called on
        // a thread that has not yet parsed any robots.txt file.
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        assertEquals(0, robotParser.getNumWarnings());
    }

    private static List<String> getLicenses(SimpleRobotRulesParser robotParser, String robotsTxt, String agent) {
        return getLicenses(robotParser, robotsTxt.getBytes(UTF_8), agent);
    }

    private static List<String> getLicenses(SimpleRobotRulesParser robotParser, byte[] robotsTxt, String agent) {
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt, "text/plain", Set.of(agent));
        RobotsExtensionData data = rules.getExtensionData(RobotsExtension.LICENSE);
        if (data == null) {
            return null;
        }
        return data.getValues();
    }

    @Test
    void testLicenseScope() {
        assertEquals(RobotsExtension.Scope.GROUP_WITH_GLOBAL_FALLBACK, RobotsExtension.LICENSE.getScope());
        assertTrue(RobotsExtension.LICENSE.isPerGroup());
        assertFalse(RobotsExtension.LICENSE.isGlobal());
        assertTrue(RobotsExtension.LICENSE.hasGlobalFallback());

        // the scope of other extensions is not changed
        assertEquals(RobotsExtension.Scope.GLOBAL, RobotsExtension.LLM_POLICY.getScope());
        assertTrue(RobotsExtension.LLM_POLICY.isGlobal());
        assertFalse(RobotsExtension.LLM_POLICY.isPerGroup());
        assertFalse(RobotsExtension.LLM_POLICY.hasGlobalFallback());
        assertEquals(RobotsExtension.Scope.GROUP, RobotsExtension.CONTENT_SIGNALS.getScope());
        assertTrue(RobotsExtension.CONTENT_SIGNALS.isPerGroup());
        assertFalse(RobotsExtension.CONTENT_SIGNALS.isGlobal());
        assertFalse(RobotsExtension.CONTENT_SIGNALS.hasGlobalFallback());
    }

    @Test
    void testLicenseNotEnabled() {
        final String robotsTxt = "License: https://example.com/license.xml" + CRLF //
                        + "User-agent: *" + CRLF //
                        + "License: https://example.com/default-license.xml" + CRLF //
                        + "Allow: /";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        assertNull(getLicenses(robotParser, robotsTxt, "mybot"));
    }

    /** RSL, section 4.4.4, example 1: a global License directive */
    @Test
    void testLicenseGlobalOnly() {
        final String robotsTxt = "License: https://example.com/license.xml" + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "Disallow: /private/";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        // applies to all crawlers, whether selecting a specific group, the
        // wildcard group or no group at all
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt, "mybot"));
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt, "somebot"));

        // a robots.txt without any group
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, "License: https://example.com/license.xml", "somebot"));
        assertEquals(0, robotParser.getNumWarnings());
    }

    /** RSL, section 4.4.4, example 2: License directives scoped to groups */
    @Test
    void testLicenseGroupOnly() {
        final String robotsTxt = "User-agent: ExampleBot" + CRLF //
                        + "Allow: /" + CRLF //
                        + "License: https://example.com/examplebot-license.xml" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Allow: /" + CRLF //
                        + "License: https://example.com/default-license.xml";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        assertEquals(List.of("https://example.com/examplebot-license.xml"), getLicenses(robotParser, robotsTxt, "examplebot"));
        assertEquals(List.of("https://example.com/default-license.xml"), getLicenses(robotParser, robotsTxt, "somebot"));

        // a License directive of a group not selected by the crawler (no
        // wildcard group) does not apply
        final String robotsTxt2 = "User-agent: ExampleBot" + CRLF //
                        + "License: https://example.com/examplebot-license.xml" + CRLF //
                        + "Allow: /";
        assertNull(getLicenses(robotParser, robotsTxt2, "somebot"));
        assertEquals(0, robotParser.getNumWarnings());
    }

    @Test
    void testLicenseGroupOverridesGlobal() throws Exception {
        byte[] robotsTxt = readFile("/robots/rsl-license-robots.txt");

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        // License directives of all groups selected by the crawler (RFC 9309
        // group merging), the global ones are ignored
        assertEquals(List.of("https://example.com/examplebot-license.xml", "http://domain.com/otherbot-license.xml"), //
                        getLicenses(robotParser, robotsTxt, "examplebot"));
        assertEquals(List.of("http://domain.com/otherbot-license.xml"), getLicenses(robotParser, robotsTxt, "otherbot"));

        // the selected group does not contain a License directive: fall back
        // to the global ones, not to those of the wildcard group
        assertEquals(List.of("https://example.com/license.xml", "https://example.com/license-2.xml"), //
                        getLicenses(robotParser, robotsTxt, "nolicensebot"));

        // no group matching the crawler: the wildcard group is selected
        assertEquals(List.of("https://example.com/default-license.xml"), getLicenses(robotParser, robotsTxt, "somebot"));

        assertEquals(0, robotParser.getNumWarnings());
    }

    @Test
    void testLicenseWildcardOrGlobalFallback() {
        // the wildcard group does not contain a License directive: fall back
        // to the global one
        final String robotsTxt = "License: https://example.com/license.xml" + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "License: https://example.com/mybot-license.xml" + CRLF //
                        + "Disallow:" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow: /private/";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        assertEquals(List.of("https://example.com/mybot-license.xml"), getLicenses(robotParser, robotsTxt, "mybot"));
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt, "somebot"));

        // the License of the wildcard group must not leak into the rules of a
        // crawler selecting a specific group, also if the wildcard group comes
        // first
        final String robotsTxt2 = "License: https://example.com/license.xml" + CRLF //
                        + "User-agent: *" + CRLF //
                        + "License: https://example.com/default-license.xml" + CRLF //
                        + "Disallow: /private/" + CRLF //
                        + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "Disallow:";
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt2, "mybot"));
        assertEquals(List.of("https://example.com/default-license.xml"), getLicenses(robotParser, robotsTxt2, "somebot"));
    }

    /**
     * Only License directives above the first User-agent line are outside of
     * any group. A License directive following the rules of a group belongs to
     * that group (RFC 9309 groups are terminated by the next User-agent line,
     * not by an empty line).
     */
    @Test
    void testLicenseAfterGroupIsNotGlobal() {
        final String robotsTxt = "User-agent: otherbot" + CRLF //
                        + "Disallow: /private/" + CRLF //
                        + CRLF //
                        + "License: https://example.com/otherbot-license.xml" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        assertEquals(List.of("https://example.com/otherbot-license.xml"), getLicenses(robotParser, robotsTxt, "otherbot"));
        assertNull(getLicenses(robotParser, robotsTxt, "somebot"));
    }

    @Test
    void testLicenseMultipleDirectives() {
        final String robotsTxt = "License: https://example.com/license-1.xml" + CRLF //
                        + "License: https://example.com/license-2.xml" + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "License: https://example.com/mybot-license-1.xml" + CRLF //
                        + "Disallow:" + CRLF //
                        + "License: https://example.com/mybot-license-2.xml" + CRLF //
                        + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        assertEquals(List.of("https://example.com/mybot-license-1.xml", "https://example.com/mybot-license-2.xml"), //
                        getLicenses(robotParser, robotsTxt, "mybot"));
        assertEquals(List.of("https://example.com/license-1.xml", "https://example.com/license-2.xml"), //
                        getLicenses(robotParser, robotsTxt, "somebot"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = { //
    "License: https://example.com/license.xml", //
                    "license: https://example.com/license.xml", //
                    "LICENSE: https://example.com/license.xml", //
                    "LiCeNsE:https://example.com/license.xml", //
                    "License :  https://example.com/license.xml  ", //
                    "License:\thttps://example.com/license.xml # comment" })
    void testLicenseDirectiveCaseInsensitive(String licenseLine) {
        final String robotsTxt = licenseLine + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt, "mybot"));
        assertEquals(0, robotParser.getNumWarnings());
    }

    @Test
    void testLicenseRelativeUrl() {
        final String robotsTxt = "License: /license.xml" + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "License: mybot-license.xml" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        // relative URLs are resolved against the URL of the robots.txt file
        SimpleRobotRules rules = robotParser.parseContent("https://www.example.com/robots.txt", robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));
        assertEquals(List.of("https://www.example.com/mybot-license.xml"), rules.getExtensionData(RobotsExtension.LICENSE).getValues());
        rules = robotParser.parseContent("https://www.example.com/robots.txt", robotsTxt.getBytes(UTF_8), "text/plain", Set.of("somebot"));
        assertEquals(List.of("https://www.example.com/license.xml"), rules.getExtensionData(RobotsExtension.LICENSE).getValues());
        assertEquals(0, robotParser.getNumWarnings());
    }

    @Test
    void testLicenseInvalidValues() {
        final String robotsTxt = "License: https://example.com/license.xml" + CRLF //
                        + "License: http://[invalid/license.xml" + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "License:" + CRLF //
                        + "License: http:///no-host.xml" + CRLF //
                        + "License: https://exa mple.com/license.xml" + CRLF //
                        + "Disallow:" + CRLF //
                        + CRLF //
                        + "User-agent: otherbot" + CRLF //
                        + "License: mailto:info@example.com" + CRLF //
                        + "License: https://example.com/otherbot-license.xml" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        // invalid values are skipped and do not count as License directives of
        // the group, the global License applies
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt, "mybot"));
        assertEquals(5, robotParser.getNumWarnings());

        assertEquals(List.of("https://example.com/otherbot-license.xml"), getLicenses(robotParser, robotsTxt, "otherbot"));
        assertEquals(List.of("https://example.com/license.xml"), getLicenses(robotParser, robotsTxt, "somebot"));
    }

    @Test
    void testLicenseInvalidRobotsUrl() {
        final String robotsTxt = "License: https://example.com/license.xml" + CRLF //
                        + "License: /relative-license.xml" + CRLF //
                        + "User-agent: mybot" + CRLF //
                        + "License: https://example.com/mybot-license.xml" + CRLF //
                        + "License: mybot-license.xml" + CRLF //
                        + "Disallow:";

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);

        // without a valid robots.txt URL, absolute License URLs are kept, while
        // relative ones cannot be resolved and are dropped with a warning
        for (String robotsUrl : new String[] { "", "not a valid url", "http://[invalid/robots.txt" }) {
            SimpleRobotRules rules = robotParser.parseContent(robotsUrl, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("mybot"));
            assertEquals(List.of("https://example.com/mybot-license.xml"), rules.getExtensionData(RobotsExtension.LICENSE).getValues(), robotsUrl);
            assertEquals(2, robotParser.getNumWarnings(), robotsUrl);

            rules = robotParser.parseContent(robotsUrl, robotsTxt.getBytes(UTF_8), "text/plain", Set.of("somebot"));
            assertEquals(List.of("https://example.com/license.xml"), rules.getExtensionData(RobotsExtension.LICENSE).getValues(), robotsUrl);
            assertEquals(2, robotParser.getNumWarnings(), robotsUrl);
        }
    }

    @SuppressWarnings("deprecation")
    @Test
    void testLicensePrefixUserAgentMatching() throws Exception {
        byte[] robotsTxt = readFile("/robots/rsl-license-robots.txt");

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.enableExtension(RobotsExtension.LICENSE);
        robotParser.setExactUserAgentMatching(false);

        // deprecated API: prefix matching of user-agent names
        SimpleRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt, "text/plain", "Mozilla/5.0 (compatible; examplebot/1.0)");
        assertEquals(List.of("https://example.com/examplebot-license.xml", "http://domain.com/otherbot-license.xml"), //
                        rules.getExtensionData(RobotsExtension.LICENSE).getValues());

        // the selected group does not contain a License directive: fall back
        // to the global ones
        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt, "text/plain", "Mozilla/5.0 (compatible; nolicensebot/1.0)");
        assertEquals(List.of("https://example.com/license.xml", "https://example.com/license-2.xml"), //
                        rules.getExtensionData(RobotsExtension.LICENSE).getValues());

        // no group matching the crawler: the wildcard group is selected
        rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt, "text/plain", "Mozilla/5.0 (compatible; mybot/1.0)");
        assertEquals(List.of("https://example.com/default-license.xml"), rules.getExtensionData(RobotsExtension.LICENSE).getValues());

        assertEquals(0, robotParser.getNumWarnings());
    }

    @ParameterizedTest
    @CsvSource({ // crawlDelayEndsGroup, robotName, isAllowed, crawlDelay
                    "false, mybot, false, 10000", //
                    "false, slurp, false, 5000", //
                    "false, semrushbot, false, " + BaseRobotRules.UNSET_CRAWL_DELAY, //
                    "true, mybot, true, 10000", //
                    "true, slurp, true, 5000", //
                    "true, semrushbot, false, " + BaseRobotRules.UNSET_CRAWL_DELAY })
    void testCrawlDelayEndsGroup(boolean crawlDelayEndsGroup, String robotName, boolean isAllowed, long crawlDelay) {
        final String robotsTxt = "User-agent: *" + CRLF //
                        + "Disallow: /wp-admin/" + CRLF //
                        + CRLF //
                        + "User-agent: Slurp" + CRLF //
                        + "Crawl-delay: 5" + CRLF //
                        + "User-agent: *" + CRLF //
                        + "Crawl-delay: 10" + CRLF //
                        + "User-agent: SemrushBot" + CRLF //
                        + "Disallow: /" + CRLF;

        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        assertFalse(robotParser.isCrawlDelayEndsGroup());
        robotParser.setCrawlDelayEndsGroup(crawlDelayEndsGroup);

        BaseRobotRules rules = robotParser.parseContent(FAKE_ROBOTS_URL, robotsTxt.getBytes(UTF_8), "text/plain", Set.of(robotName));
        assertEquals(isAllowed, rules.isAllowed("http://domain.com/some-article/"));
        assertEquals(crawlDelay, rules.getCrawlDelay());
        if (robotName.equals("mybot")) {
            // the rules of all wildcard groups are merged
            assertFalse(rules.isAllowed("http://domain.com/wp-admin/"));
        }
    }

    @ParameterizedTest
    @CsvSource({ "false", "true" })
    void testCrawlDelayEndsGroupRulesAfterCrawlDelay(boolean crawlDelayEndsGroup) throws Exception {
        SimpleRobotRulesParser robotParser = new SimpleRobotRulesParser();
        robotParser.setCrawlDelayEndsGroup(crawlDelayEndsGroup);

        // rules following the Crawl-delay belong to the same group
        byte[] robotsTxt = readFile("/robots/twitter.com-robots.txt");
        BaseRobotRules rules = robotParser.parseContent("http://twitter.com/robots.txt", robotsTxt, "text/plain", Set.of("slurp"));
        assertEquals(1000, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("http://twitter.com/someuser?page=2"));
        assertFalse(rules.isAllowed("http://twitter.com/someuser/with_friends"));
        assertTrue(rules.isAllowed("http://twitter.com/someuser"));

        rules = robotParser.parseContent("http://twitter.com/robots.txt", robotsTxt, "text/plain", Set.of("msnbot"));
        assertEquals(10000, rules.getCrawlDelay());
        assertFalse(rules.isAllowed("http://twitter.com/someuser/with_friends"));
    }

    private byte[] readFile(String filename) throws Exception {
        byte[] bigBuffer = new byte[100000];
        InputStream is = SimpleRobotRulesParserTest.class.getResourceAsStream(filename);
        int len = is.read(bigBuffer);
        return Arrays.copyOf(bigBuffer, len);
    }
}
