/**
 * Copyright 2026 Crawler-Commons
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

package crawlercommons.sitemaps.extension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;

import org.junit.jupiter.api.Test;

import crawlercommons.sitemaps.extension.VideoAttributes.VideoPriceType;

public class ExtensionMetadataTest {

    enum TestEnum {
        FOO, BAR, BAZ
    }

    enum TestAliasedEnum implements ExtensionMetadata.AliasedEnum<TestAliasedEnum> {
        FOO("fooo", "foooo", "fooooo"), BAR, BAZ("bazz", "bazzz", "bazzzz");

        String[] aliasNames;

        TestAliasedEnum(String... aliasNames) {
            this.aliasNames = aliasNames;
        }

        @Override
        public String[] getAliasNames() {
            return aliasNames;
        }
    }

    @Test
    public void testUrlEquals() throws MalformedURLException, URISyntaxException {
        URL url1 = new URI("https://www.example.com/").toURL();
        URL url2 = new URI("https://www.example.org/").toURL();
        assertTrue(ExtensionMetadata.urlEquals(null, null));
        assertFalse(ExtensionMetadata.urlEquals(null, url1));
        assertTrue(ExtensionMetadata.urlEquals(url1, url1));
        assertFalse(ExtensionMetadata.urlEquals(url1, url2));
    }

    @Test
    public void testValueOfIgnoreCase() {
        assertSame(TestEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, "FOO"));
        assertSame(TestEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, "foo"));
        assertSame(TestEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, "  fOo  "));
        assertSame(TestEnum.BAR, ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, "BAR "));
        assertSame(TestEnum.BAZ, ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, " baz"));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, "qux"));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, null));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, ""));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestEnum.class, "   "));
    }

    @Test
    public void testValueOfIgnoreCaseAliasedEnum() {
        assertSame(TestAliasedEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "FOO"));
        assertSame(TestAliasedEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "foo"));
        assertSame(TestAliasedEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "  fOo  "));
        assertSame(TestAliasedEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "fooo"));
        assertSame(TestAliasedEnum.FOO, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "  fOoOO  "));
        assertSame(TestAliasedEnum.BAR, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "BAR "));
        assertSame(TestAliasedEnum.BAZ, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, " baz"));
        assertSame(TestAliasedEnum.BAZ, ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, " bazZZ "));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "qux"));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, null));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, ""));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(TestAliasedEnum.class, "   "));
    }

    @Test
    public void testValueOfIgnoreCaseVideoPriceType() {
        assertSame(VideoPriceType.own, ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, "OWN"));
        assertSame(VideoPriceType.own, ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, " Purchase "));
        assertSame(VideoPriceType.rent, ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, " rent "));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, "qux"));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, null));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, ""));
        assertThrows(IllegalArgumentException.class, () -> ExtensionMetadata.valueOfIgnoreCase(VideoPriceType.class, "   "));
    }
}
