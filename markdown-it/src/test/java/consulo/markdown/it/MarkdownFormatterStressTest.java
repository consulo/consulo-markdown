/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package consulo.markdown.it;

import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiFile;
import org.assertj.core.api.SoftAssertions;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * The formatter may move the text of a document, but the document is rendered as before, whatever it is.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownFormatterStressTest {
    private static final String TABS_IN_LIST = "text\twith\ttabs\n\n1.\ttab\n\n\ttext of it\n";
    private static final String QUOTES_IN_QUOTES = "> a\n>> b\n>>> c with some text which is long enough\n> d\n";
    private static final String HEADER_WITH_TWO_LINES = "header\n===\ntext\nheader\n---\ntext\n";

    private static final List<String> ODD_DOCUMENTS = List.of(
        "",
        " ",
        "\n",
        "\n\n\n",
        "   \n\t\n  \n",
        "x",
        "\n\n  text after blank lines",
        "text without a line end   ",
        // tables which are not finished
        "|",
        "||\n||\n",
        "| a | b |\n",
        "| a | b |\n|---|",
        "| a | b |\n|---|---|",
        "| a | b |\n|---|---|\n| 1",
        "| a | b |\n|---|---|\n| 1 | 2 | 3 |\n|\n",
        "| a | b |\n|:-:|--:|\n| 1 |\n\n| c |\n|---|\n",
        "a | b\n--- | ---\n1 | 2\n",
        "| a \\| b | `c | d` |\n|---|---|\n| [x](y) | **z** |\ntext right after the table\n",
        "- item\n\n  | a | b |\n  |---|---|\n  | long cell | 2 |\n\n- item\n",
        "> | a | b |\n> |---|---|\n> | long cell | 2 |\n",
        // deep and broken lists
        "* a\n  * b\n    * c\n      * d\n        * e\n          * f\n            * g with some text which is long\n",
        "- a\n - b\n  - c\n   - d\n    - e\n",
        "1. a\n   1. b\n      1. c\n\n         paragraph of c\n\n      text of b\n",
        "- - - a\n- + b\n",
        "-\n*\n+\n1.\n",
        "- a\n\n\n\n- b\n\n      code of b\n\n- c\n",
        "* item\nlazy text\n    more lazy text\n* item\n",
        "123456789. long number\n              * item under it\n",
        "- [ ] open\n- [x] done\n    - [ ] nested\n",
        "- ```\n  code\n    more code\n  ```\n- ```java\n  not closed\n",
        "- # header in a list\n- > quote in a list\n  > second line\n",
        // tabs
        "\ttab code\n\t\tmore\n",
        "*\ttab item\n\t*\tnested\n\t\t*\tnested deeper\n",
        TABS_IN_LIST,
        // quotes
        "> a\n>b\n>  c\n",
        QUOTES_IN_QUOTES,
        ">\n>\n> a\n>\n",
        "> a\nlazy\n> b\n\n> c\n",
        "> - a\n>   - b\n> \n>   text of the item\n",
        "> ```\n> code\n>   code\n> ```\n",
        ">     code in a quote\n",
        // html
        "<div>\n  <p>  text   of html </p>\n</div>\n",
        "<div>\n\n*text*  in a   block\n\n</div>\n",
        "text <b>bold</b><br/> text <!-- a   comment --> and text\n",
        "<!--\n  a comment\n    with indents\n-->\n",
        "<details>\n<summary>S</summary>\n\n```\ncode\n```\n\n</details>\n",
        // headers and rules
        HEADER_WITH_TWO_LINES,
        "long header which does not fit into the margin of the page\n----------------------------------------------------------\n",
        "#\n##\n### \n####### not a header\n#not a header\n",
        "# header #\ntext\n## header ##   \n",
        "***\n---\n___\n* * *\n- - -\n",
        // links
        "[link]: http://example.com \"title\"\n[other]: <http://example.com/a b>\n    'title'\ntext [link] [text][other]\n",
        "[broken](http://example.com\n[a [b] c](d) ![image](e \"t\") ![](f)\n",
        "http://example.com/a/very/long/address/which/is/longer/than/the/margin/of/the/page <a@b.c> <http://example.com>\n",
        // inline
        "a  \nb\\\nc   d\n",
        "**a *b `c` d* e**f _g_h__i__ ~~j~~ ***k***\n",
        "`` a ` b `` ` c\nd ` ```e```\n",
        "**not closed *text `of all\nkinds\n",
        "&nbsp;&amp; \\* \\_ \\` a_b_c 2 * 3 * 4 1. 2) - +\n",
        "word " + "w".repeat(150) + " word\n",
        "many words of the text which wrap before 1. a number or - a dash or + a plus or # a hash or > an arrow\n",
        "text\u00a0with\u2003other\u2028spaces \ud83d\ude00\ud83d\udc4d\ud83c\udfff \u4e2d\u6587\n",
        // code
        "```\nnot closed\n  code\n",
        "```\n```\n\n~~~\n```\n~~~\n",
        "text\n```js\nif (a)   {b}\n```\ntext\n",
        "    code\n\n\n    code\n\n        code\ntext\n",
        "!!! note\n    text\n???+ tip \"T\"\n\n    a\n\n    b\ntext\n",
        "---\na: 1\n---\n---\nb: 2\n---\n",
        "---\nnot closed: 1\n\n- a\n",
        "> [!NOTE]\n> a\n\n> [!TIP] b\n> c\n"
    );

    /**
     * Documents by their text or by the name of their file.
     */
    private static final Set<String> RENDERED_DIFFERENTLY = Set.of(
        // Our parser finds the text of the item only when one space stands after the marker, and a code block when there is a tab.
        // For the other parsers it is the text of the item before and after
        TABS_IN_LIST,
        // Our parser takes only one line for the text of such a header. For the other parsers both lines are the header, joined or not
        HEADER_WITH_TWO_LINES,
        // The text of this case after the formatting has no space where the line break after the parenthesis was
        "reflow_opening_parenthesis_before.md",
        // The text of this case after the formatting has a line break in a word which is longer than a line
        "reflow_text_glued_to_emphasis_before.md"
    );

    private static final Set<String> UNSTABLE_DOCUMENTS = Set.of(
        // The first run makes one space of the tabs after the markers, and only then our parser finds the text of the item
        TABS_IN_LIST,
        // A wrapped line gets the markers as they are before the first line, ">> >", and the next run puts spaces between them
        QUOTES_IN_QUOTES
    );

    @ParameterizedTest
    @CsvSource({"20, true", "20, false", "40, true", "40, false", "120, true", "120, false"})
    public void documentIsRenderedAsBefore(int rightMargin, boolean keepLineBreaks, CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(StandardCodeStyle.RIGHT_MARGIN, rightMargin);
            values.set(MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS, keepLineBreaks);
        });
        SoftAssertions assertions = new SoftAssertions();
        for (Map.Entry<String, String> entry : documents().entrySet()) {
            String name = entry.getKey();
            String text = entry.getValue();
            PsiFile file = MarkdownItTestUtil.addFile(fixture, text);
            try {
                MarkdownItTestUtil.reformat(file, settings);
                String once = MarkdownItTestUtil.getText(file);
                if (!RENDERED_DIFFERENTLY.contains(text) && !RENDERED_DIFFERENTLY.contains(name)) {
                    assertions.assertThat(MarkdownItTestUtil.render(once))
                        .as("HTML of %s:%n%s%n=>%n%s", name, text, once)
                        .isEqualTo(MarkdownItTestUtil.render(text));
                }

                if (!UNSTABLE_DOCUMENTS.contains(text)) {
                    MarkdownItTestUtil.reformat(file, settings);
                    assertions.assertThat(MarkdownItTestUtil.getText(file)).as("%s formatted again", name).isEqualTo(once);
                }
            }
            catch (Exception | AssertionError e) {
                assertions.fail("cannot format " + name + ":\n" + text, e);
            }
        }
        assertions.assertAll();
    }

    private static Map<String, String> documents() throws Exception {
        Map<String, String> documents = new TreeMap<>();
        for (int i = 0; i < ODD_DOCUMENTS.size(); i++) {
            documents.put("odd document " + i, ODD_DOCUMENTS.get(i));
        }
        URL root = Objects.requireNonNull(MarkdownFormatterStressTest.class.getResource("/formatter"));
        try (Stream<Path> files = Files.walk(Path.of(root.toURI()))) {
            for (Path path : files.filter(path -> path.toString().endsWith(".md")).toList()) {
                documents.put(path.getFileName().toString(), Files.readString(path));
            }
        }
        return documents;
    }
}
