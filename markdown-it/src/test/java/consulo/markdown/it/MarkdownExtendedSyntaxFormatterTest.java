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
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiFile;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Extensions of Markdown our parser does not know: it takes them for paragraphs, headers and code blocks, and the formatter has to leave
 * them as they are.
 */
@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownExtendedSyntaxFormatterTest {
    private static final String FRONT_MATTER = """
        ---
        title: Some title
        other_property: Some property value
        some_other_property: 'quoted string literal'
        tags:
          - some tag
          - some other tag
        ---
        """;

    private static final String ODD_FRONT_MATTER = """
        ---
        # a comment which is not a header
        title:   three spaces and a long value which does not fit into the margin of twenty

        authors:
          - name:  first
            roles: [ "a",   "b" ]

          - name: second
        nested:
            deep:
              deeper: |
                 * text of a scalar
                1. with odd indents


        "last": 1
        ---
        """;

    @ParameterizedTest
    @ValueSource(ints = {20, 120})
    public void frontMatterStays(int rightMargin, CodeInsightTestFixture fixture) throws Exception {
        for (String frontMatter : new String[]{FRONT_MATTER, ODD_FRONT_MATTER}) {
            String text = frontMatter + "\n# Some header\n\nSome paragraph text\n";
            checkStays(fixture, text, reflowSettings(rightMargin));
            checkStays(fixture, frontMatter, reflowSettings(rightMargin));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {20, 120})
    public void frontMatterStaysWhenTextIsFormatted(int rightMargin, CodeInsightTestFixture fixture) throws Exception {
        String result = MarkdownItTestUtil.reformat(
            fixture,
            ODD_FRONT_MATTER + "\n#   Some header\n*  item\n",
            reflowSettings(rightMargin)
        );
        assertThat(result).isEqualTo(ODD_FRONT_MATTER + "\n# Some header\n\n* item\n");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "!!! note\n    text of the note\n",
        "!!! note \"Title of the note\"\n    first line\n    second line\n\nText after it.\n",
        "??? note\n    collapsed\n",
        "Text.\n\n!!! warning\n\n    First paragraph.\n\n    Second paragraph.\n"
    })
    public void admonitionStays(String text, CodeInsightTestFixture fixture) throws Exception {
        checkStays(fixture, text, reflowSettings(40));
    }

    @ParameterizedTest
    @ValueSource(strings = {"NOTE", "TIP", "IMPORTANT", "WARNING", "CAUTION"})
    public void alertKeepsItsTitleLine(String type, CodeInsightTestFixture fixture) throws Exception {
        String text = "> [!" + type + "]\n> Useful information.\n";
        checkStays(fixture, text, reflowSettings(120));
        checkStays(fixture, "Text.\n\n" + text + "\nText after it.\n", reflowSettings(120));
    }

    private static CodeStyleSettings reflowSettings(int rightMargin) {
        return MarkdownItTestUtil.settings(values -> {
            values.set(StandardCodeStyle.RIGHT_MARGIN, rightMargin);
            values.set(MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS, false);
        });
    }

    private static void checkStays(CodeInsightTestFixture fixture, String text, CodeStyleSettings settings) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, text);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(text);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).as("formatted again").isEqualTo(text);
    }
}
