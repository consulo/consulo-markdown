/*
 * Copyright 2000-2026 JetBrains s.r.o. and contributors.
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
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiFile;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.intellij.plugins.markdown.lang.formatter.settings.TableStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownTableFormatterTest {
    @ParameterizedTest
    @ValueSource(strings = {
        "single_table",
        "multiple_tables",
        "table_without_end_newline",
        "chinese_table_test",
        "emoji_table",
        "table_with_colored_boxes",
        "emoji_sequence_table",
        "table_inside_list_item",
        "table_with_tabs",
        "table_with_tab_inside_cell_text"
    })
    public void tablesAreAligned(String name, CodeInsightTestFixture fixture) throws Exception {
        checkTwice(
            fixture,
            MarkdownItTestUtil.loadText("formatter/tables/" + name + ".before.md"),
            MarkdownItTestUtil.loadText("formatter/tables/" + name + ".after.md"),
            settings(TableStyle.ALIGNED, 4)
        );
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 4, 8})
    public void tabsOfCodeSpansKeepAlignment(int tabSize, CodeInsightTestFixture fixture) throws Exception {
        String leftContent = " `a\tb`" + " ".repeat(tabSize == 2 ? 7 : 5);
        String rightContent = tabSize == 8 ? "    `a\tb`     " : "        `a\tb` ";
        Map<String, String> contents = new LinkedHashMap<>();
        contents.put(":-------------", leftContent);
        contents.put("-------------:", rightContent);
        contents.put(":------------:", "    `a\tb`     ");
        for (Map.Entry<String, String> entry : contents.entrySet()) {
            String header = "| abcdefghijkl | x |\n|" + entry.getKey() + "|---|\n";
            checkTwice(
                fixture,
                header + "| `a\tb` | y |",
                header + "|" + entry.getValue() + "| y |",
                settings(TableStyle.ALIGNED, tabSize)
            );
        }
    }

    @Test
    public void compactTable(CodeInsightTestFixture fixture) throws Exception {
        checkTwice(
            fixture,
            """
                |Character|Meaning|
                |---------|-------|
                |Y|Yes|
                |N|No|""",
            """
                | Character | Meaning |
                | --- | --- |
                | Y | Yes |
                | N | No |""",
            settings(TableStyle.COMPACT, 4)
        );
    }

    @Test
    public void tightTable(CodeInsightTestFixture fixture) throws Exception {
        checkTwice(
            fixture,
            """
                | Character | Meaning |
                | --- | --- |
                | Y | Yes |
                | N | No |""",
            """
                |Character|Meaning|
                |---|---|
                |Y|Yes|
                |N|No|""",
            settings(TableStyle.TIGHT, 4)
        );
    }

    /**
     * Not by the range of the file, but as an element.
     */
    @Test
    public void tableOfReformattedFileElement(CodeInsightTestFixture fixture) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, """
            |Character|Meaning|
            |---------|-------|
            |Y|Yes|""");
        MarkdownItTestUtil.writeWithSettings(
            fixture.getProject(),
            settings(TableStyle.COMPACT, 4),
            () -> CodeStyleManager.getInstance(fixture.getProject()).reformat(file)
        );
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo("""
            | Character | Meaning |
            | --- | --- |
            | Y | Yes |""");
    }

    @Test
    public void tableAfterWrappedQuote(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(StandardCodeStyle.RIGHT_MARGIN, 80);
            values.set(MarkdownCodeStyle.FORMAT_TABLES, true);
            values.set(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP, true);
        });
        String quote = "> This is a long sentence that contains formatted text at a place that will be _reformatted_ and when it is "
            + "reformatted, it will be reformatted in a way that\n> is not the way it should be done.\n\n";
        String result = MarkdownItTestUtil.reformat(
            fixture,
            quote + """
                | one | two | three | four |
                |-----|-----|-------|------|
                | 1 | 2 | 3 | 4 |
                | 5 | 6 | 7 | 8 |""",
            settings
        );
        assertThat(result).endsWith("""


            | one | two | three | four |
            |-----|-----|-------|------|
            | 1   | 2   | 3     | 4    |
            | 5   | 6   | 7     | 8    |""");
        assertThat(result.lines().takeWhile(line -> !line.isEmpty())).allMatch(line -> line.startsWith("> ") && line.length() <= 80);
    }

    private static CodeStyleSettings settings(TableStyle style, int tabSize) {
        return MarkdownItTestUtil.settings(values -> {
            values.set(MarkdownCodeStyle.FORMAT_TABLES, true);
            values.set(MarkdownCodeStyle.TABLE_STYLE, style);
            values.set(StandardCodeStyle.TAB_SIZE, tabSize);
        });
    }

    private static void checkTwice(CodeInsightTestFixture fixture, String before, String after, CodeStyleSettings settings)
        throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, before);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(after);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).as("formatted again").isEqualTo(after);
    }
}
