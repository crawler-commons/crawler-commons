package crawlercommons.utils;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;

import crawlercommons.url.CrawlerURL;

public class URLUtils {

    /**
     * Checks whether a string, e.g. a host name, contains only ASCII
     * characters.
     * 
     * @param str
     *            the string to check
     * @return true if all characters are ASCII or the string is empty
     */
    public static boolean isAscii(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (str.charAt(i) > 127) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks whether the first path segment of a URL specification contains a
     * colon, but the part before the colon is not a valid scheme according to
     * <a href="https://www.rfc-editor.org/info/rfc3986/#section-3.1">RFC 3986,
     * section 3.1</a>.
     * 
     * <p>
     * Browsers and {@code java.net.URL} read such a specification as a relative
     * path, while {@code java.net.URI} fails to parse it.
     * </p>
     * 
     * @param spec
     *            the URL specification to check
     * @return true if there is a colon in the first path segment which does not
     *         terminate a valid scheme
     */
    private static boolean hasColonWithoutScheme(String spec) {
        boolean validScheme = true;
        for (int i = 0; i < spec.length(); i++) {
            char c = spec.charAt(i);
            if (c == ':') {
                return i == 0 || !validScheme;
            }
            if (c == '/' || c == '?' || c == '#') {
                return false;
            }
            boolean isAlpha = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
            boolean isDigitOrMark = (c >= '0' && c <= '9') || c == '+' || c == '-' || c == '.';
            if (!isAlpha && (i == 0 || !isDigitOrMark)) {
                validScheme = false;
            }
        }
        return false;
    }

    /**
     * Resolves a URL against a base URL.
     * 
     * <p>
     * Context: this helper was introduced when migrating callers from using
     * {@code java.net.URL} constructors to {@code URI}. The raw
     * {@code URI.resolve} semantics differ in a few corner cases from
     * {@code URL}-based resolution did. To avoid scattering ad-hoc fixes across
     * the codebase, the normalization logic lives here so resolution behavior
     * is consistent and easier to maintain.
     * </p>
     * 
     * @param base
     *            the base URL
     * @param spec
     *            the URL specification to resolve
     * @return the resolved URL
     * @throws MalformedURLException
     *             if the URL cannot be resolved
     */
    public static URL resolve(URL base, String spec) throws MalformedURLException {
        try {
            if (base == null) {
                return new URI(spec).toURL();
            }

            String resolvedSpec = spec;
            if (hasColonWithoutScheme(spec)) {
                // Prepending "./" makes a spec with a colon in the first path
                // segment (e.g. ":23" or "User_talk:anonymous") a valid
                // relative path reference.
                resolvedSpec = "./" + spec;
            } else if (spec.startsWith("?")) {
                // Handle pure query targets, as browsers resolve differently
                // than RFC 3986.
                // Prepend the base path's file component to spec.
                String basePath = base.getPath();
                if (basePath != null && !basePath.isEmpty()) {
                    int lastSlash = basePath.lastIndexOf('/');
                    if (lastSlash > -1 && lastSlash < (basePath.length() - 1)) {
                        // Prepend "./" as well: a file component with a
                        // colon (e.g. "Special:NewPages") would otherwise be
                        // read as a URI scheme.
                        resolvedSpec = "./" + basePath.substring(lastSlash + 1) + spec;
                    }
                }
            }

            return base.toURI().resolve(resolvedSpec).toURL();
        } catch (Exception e) {
            throw (MalformedURLException) new MalformedURLException(e.getMessage()).initCause(e);
        }
    }

    /**
     * Resolves a URL against a base URL.
     *
     * <p>
     * Overload accepting a {@code java.net.URI} base, added for issue #556 to
     * let callers that already hold a {@code URI} avoid converting to
     * {@code java.net.URL} first. It delegates to
     * {@link #resolve(URL, String)} so resolution semantics stay identical.
     * </p>
     *
     * @param base
     *            the base URL, or {@code null}
     * @param spec
     *            the URL specification to resolve
     * @return the resolved URL
     * @throws MalformedURLException
     *             if the URL cannot be resolved
     */
    public static URL resolve(URI base, String spec) throws MalformedURLException {
        if (base == null) {
            return resolve((URL) null, spec);
        }
        try {
            return resolve(base.toURL(), spec);
        } catch (MalformedURLException e) {
            throw e;
        } catch (Exception e) {
            throw (MalformedURLException) new MalformedURLException(e.getMessage()).initCause(e);
        }
    }

    /**
     * Resolves a URL against a base URL.
     *
     * <p>
     * Overload accepting a {@link CrawlerURL} base, added for issue #556 to let
     * callers pass the lazily-converting wrapper directly. It delegates to
     * {@link #resolve(URL, String)} so resolution semantics stay identical.
     * </p>
     *
     * @param base
     *            the base URL, or {@code null}
     * @param spec
     *            the URL specification to resolve
     * @return the resolved URL
     * @throws MalformedURLException
     *             if the URL cannot be resolved
     */
    public static URL resolve(CrawlerURL base, String spec) throws MalformedURLException {
        if (base == null) {
            return resolve((URL) null, spec);
        }
        try {
            return resolve(base.toJavaURL(), spec);
        } catch (MalformedURLException e) {
            throw e;
        } catch (Exception e) {
            throw (MalformedURLException) new MalformedURLException(e.getMessage()).initCause(e);
        }
    }
}
