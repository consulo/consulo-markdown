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

import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiFile;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.formatter.BlockQuotePostFormatProcessor;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownFormatterTest {
    /**
     * A case is {@code name_before.md} and {@code name_after.md}, or {@code name.md} when the text stays as it is.
     * <p>
     * The case "fences" is not here: its text after has a fence with formatted Markdown, and we do not format the code of a fence. The rest
     * of it is {@link #codeOfFencesStays}.
     */
    @ParameterizedTest(name = "{6}")
    @CsvSource(delimiter = '|', textBlock = """
        # margin | keep breaks | quote arrows | on typing | wrap | wrap in quotes | name
        40  | false | false | true  | true  | true  | smoke
        40  | false | false | true  | true  | true  | headers
        90  | false | false | true  | true  | true  | do_not_wrap_ATX_headers_with_codespans
        40  | false | false | true  | true  | true  | paragraphs
        40  | false | false | true  | true  | true  | lists
        40  | false | false | true  | true  | true  | keep_indentation_before_braces_in_list_items
        40  | false | false | true  | true  | true  | reflow_list_items_with_unbreakable_first_elements
        80  | false | false | true  | true  | true  | keep_long_unbreakable_list_items_on_one_line
        80  | false | false | true  | true  | true  | reflow_after_a_long_first_list_word
        120 | true  | false | true  | true  | true  | reflow_list_items_with_long_words_and_links_at_default_margin
        40  | false | false | true  | true  | true  | blockquotes
        40  | false | false | true  | true  | true  | codeblocks
        40  | false | false | true  | true  | true  | html_code_block
        40  | false | false | true  | true  | true  | codespan
        120 | false | false | true  | true  | true  | reflow_codespan
        40  | false | false | true  | true  | true  | tables
        40  | false | false | true  | true  | true  | reflow
        100 | false | false | true  | true  | true  | reflow_before_inline_elements
        100 | false | true  | true  | true  | true  | reflow_before_inline_elements_in_blockquote
        40  | false | false | true  | true  | true  | long_table
        40  | false | false | true  | true  | true  | punctuation
        40  | false | false | true  | true  | true  | reflow_parenthesized_text
        40  | false | false | true  | true  | true  | reflow_short_parenthesized_text
        40  | false | false | true  | true  | true  | reflow_short_codespan_parenthesized_text
        80  | false | false | true  | true  | true  | reflow_emphasis_parenthesized_text_margin_80
        60  | false | false | true  | true  | true  | reflow_emphasis_parenthesized_text_margin_60
        40  | false | false | true  | true  | true  | reflow_emphasis_parenthesized_text_margin_40
        40  | false | false | true  | true  | true  | reflow_linked_parenthesized_text
        40  | false | false | true  | true  | true  | reflow_opening_parenthesis
        40  | false | false | true  | true  | true  | reflow_closing_parenthesis
        80  | false | false | true  | true  | true  | reflow_no_extra_new_lines
        60  | false | false | true  | true  | true  | reflow_no_extra_new_lines_keep_line_breaks_margin_60
        40  | false | false | true  | true  | true  | reflow_no_extra_new_lines_keep_line_breaks_margin_40
        120 | true  | false | true  | true  | true  | keep_line_breaks_inside_text_block
        120 | true  | false | true  | true  | true  | keep_line_breaks_before_inline_elements
        40  | false | false | true  | true  | true  | reflow_text_glued_to_emphasis
        120 | false | false | true  | true  | true  | reflow_text_glued_to_parenthesis
        40  | false | false | true  | true  | true  | emphasis
        80  | false | false | true  | true  | true  | links_without_blank_lines
        80  | false | true  | true  | true  | true  | blockquote_with_emphasis_wrap
        90  | true  | true  | true  | true  | true  | blockquote_continuation_lines_respect_right_margin
        90  | true  | true  | true  | true  | true  | multiline_blockquote_continuation_lines_respect_right_margin
        90  | false | true  | true  | true  | true  | multiline_blockquote_continuation_lines_respect_right_margin_without_line_breaks
        90  | true  | true  | true  | true  | true  | nested_blockquote_continuation_lines_respect_right_margin
        80  | true  | true  | true  | true  | true  | blockquote_with_multiline_inline_elements_keeps_markers
        80  | true  | true  | true  | true  | true  | blockquote_with_long_link
        80  | false | false | true  | true  | false | do_not_wrap_text_inside_block_quotes
        80  | false | true  | true  | true  | false | do_not_wrap_text_inside_block_quotes_with_quote_arrows
        80  | false | true  | true  | true  | true  | blockquote_with_list_item_wrap
        80  | false | true  | true  | true  | true  | blockquote_with_numbered_list
        120 | false | true  | true  | true  | true  | blockquote_wrapping_does_not_create_numbered_list
        20  | false | false | true  | true  | true  | unusual_whitespace_before_text
        120 | false | false | false | false | true  | do_not_wrap_codespan_when_wrap_settings_disabled
        120 | false | false | true  | true  | true  | reflow_apostrophe_as_word_boundary
        40  | false | false | true  | true  | true  | admonitions
        40  | false | false | true  | true  | true  | admonitions_with_blank_line
        40  | false | false | true  | true  | true  | admonitions_with_custom_title
        40  | false | false | true  | true  | true  | admonitions_multi_paragraph
        40  | false | false | true  | true  | true  | admonitions_collapsible
        40  | false | false | true  | true  | true  | admonitions_followed_by_paragraph
        40  | false | false | true  | true  | true  | reflow_does_not_split_emphasis_markers
        """)
    public void textIsFormatted(
        int rightMargin,
        boolean keepLineBreaks,
        boolean insertQuoteArrows,
        boolean wrapOnTyping,
        boolean wrapTextIfLong,
        boolean wrapTextInsideBlockquotes,
        String name,
        CodeInsightTestFixture fixture
    ) throws Exception {
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(StandardCodeStyle.RIGHT_MARGIN, rightMargin);
            values.set(StandardCodeStyle.WRAP_ON_TYPING, wrapOnTyping);
            values.set(MarkdownCodeStyle.WRAP_TEXT_IF_LONG, wrapTextIfLong);
            values.set(MarkdownCodeStyle.WRAP_TEXT_INSIDE_BLOCKQUOTES, wrapTextInsideBlockquotes);
            values.set(MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS, keepLineBreaks);
            values.set(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP, insertQuoteArrows);
            // the texts of the cases are older than the formatting of tables
            values.set(MarkdownCodeStyle.FORMAT_TABLES, false);
        });
        boolean changed = MarkdownItTestUtil.hasText("formatter/" + name + "_before.md");
        String before = MarkdownItTestUtil.loadText("formatter/" + name + (changed ? "_before.md" : ".md"));
        String after = changed ? MarkdownItTestUtil.loadText("formatter/" + name + "_after.md") : before;
        checkTwice(fixture, before, after, settings);
    }

    @Test
    public void codeOfFencesStays(CodeInsightTestFixture fixture) throws Exception {
        String start = "Normal paragraph before fence";
        String before = MarkdownItTestUtil.loadText("formatter/fences_before.md");
        String after = MarkdownItTestUtil.loadText("formatter/fences_after.md");
        checkTwice(fixture, before.substring(before.indexOf(start)), after.substring(after.indexOf(start)), reflowSettings(40));

        String notFormatted = "```markdown\n#  header\n* item\n  * item\n ```\n";
        checkTwice(fixture, notFormatted, notFormatted, reflowSettings(40));
    }

    /**
     * A long line wrapped at a margin does not collect line breaks when it is wrapped again at a smaller one.
     */
    @Test
    public void textIsReflowedAfterMarginDecreased(CodeInsightTestFixture fixture) throws Exception {
        String after = MarkdownItTestUtil.loadText("formatter/text_block_reflow_after_decreasing_margin_after.md");
        PsiFile file = MarkdownItTestUtil.addFile(
            fixture,
            MarkdownItTestUtil.loadText("formatter/text_block_reflow_after_decreasing_margin_before.md")
        );
        MarkdownItTestUtil.reformat(file, reflowSettings(100));
        MarkdownItTestUtil.reformat(file, reflowSettings(80));
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(after);
        MarkdownItTestUtil.reformat(file, reflowSettings(80));
        assertThat(MarkdownItTestUtil.getText(file)).as("formatted again").isEqualTo(after);
    }

    @Test
    public void textAfterLongFirstWordOfListItemIsWrapped(CodeInsightTestFixture fixture) throws Exception {
        String after = MarkdownItTestUtil.loadText("formatter/reformatAfterLongFirstListWord.after.md");
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(StandardCodeStyle.RIGHT_MARGIN, 80);
            values.set(StandardCodeStyle.WRAP_ON_TYPING, true);
        });
        checkTwice(fixture, "- " + "A".repeat(80) + " text more words\n", after, settings);
    }

    @ParameterizedTest
    @CsvSource({"2, 1", "1, 2"})
    public void biggerMinimumOfBlankLinesWinsBetweenTableAndHeader(
        int minimumAroundHeader,
        int minimumAroundBlock,
        CodeInsightTestFixture fixture
    ) throws Exception {
        String table = """
            | Name | Item |
            |------|------|
            | Desk | Lamp |""";
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(MarkdownCodeStyle.MIN_LINES_AROUND_HEADER, minimumAroundHeader);
            values.set(MarkdownCodeStyle.MIN_LINES_AROUND_BLOCK_ELEMENTS, minimumAroundBlock);
            values.set(MarkdownCodeStyle.FORMAT_TABLES, false);
        });
        checkTwice(
            fixture,
            "# Before the table\n\n" + table + "\n\n# After the table",
            "# Before the table\n\n\n" + table + "\n\n\n# After the table",
            settings
        );
    }

    @ParameterizedTest
    @CsvSource({"sublists_with_fixed_indents_enabled, true", "sublists_with_fixed_indents_disabled, false"})
    public void sublistsAreIndented(String name, boolean fixedIndents, CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(MarkdownCodeStyle.USE_FIXED_INDENTS_FOR_SUBLISTS, fixedIndents);
            values.set(StandardCodeStyle.INDENT_SIZE, 4);
        });
        checkTwice(
            fixture,
            MarkdownItTestUtil.loadText("formatter/" + name + "_before.md"),
            MarkdownItTestUtil.loadText("formatter/" + name + "_after.md"),
            settings
        );
    }

    @Test
    public void indentSmallerThanNumberKeepsSublist(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> {
            values.set(MarkdownCodeStyle.USE_FIXED_INDENTS_FOR_SUBLISTS, true);
            values.set(StandardCodeStyle.INDENT_SIZE, 2);
        });
        checkTwice(fixture, "1. foo\n   * bar\n      * baz", "1. foo\n   * bar\n     * baz", settings);
    }

    @Test
    public void quoteOutsideOfReformattedRangeStays(CodeInsightTestFixture fixture) throws Exception {
        String text = "> Quote\nLazy text\n\nParagraph";
        PsiFile file = MarkdownItTestUtil.addFile(fixture, text);
        TextRange paragraph = TextRange.from(text.indexOf("Paragraph"), "Paragraph".length());
        MarkdownItTestUtil.writeWithSettings(
            fixture.getProject(),
            quoteSettings(),
            () -> CodeStyleManager.getInstance(fixture.getProject()).reformatText(file, List.of(paragraph))
        );
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(text);
    }

    @Test
    public void rangeOfQuoteProcessorHasInsertedMarkers(CodeInsightTestFixture fixture) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, "> Quote\nLazy text\n\nParagraph");
        TextRange range = processQuotes(file, new TextRange(0, MarkdownItTestUtil.getText(file).length()));
        String text = MarkdownItTestUtil.getText(file);
        assertThat(text).isEqualTo("> Quote\n> Lazy text\n\nParagraph");
        assertThat(range).isEqualTo(new TextRange(0, text.length()));
    }

    @Test
    public void rangeOfQuoteProcessorHasMarkerAtItsEnd(CodeInsightTestFixture fixture) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, "> Quote\nLazy text");
        TextRange range = processQuotes(file, new TextRange(0, "> Quote\n".length()));
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo("> Quote\n> Lazy text");
        assertThat(range).isEqualTo(new TextRange(0, "> Quote\n> ".length()));
    }

    @Test
    public void quoteProcessorSkipsQuoteWhichOnlyTouchesRange(CodeInsightTestFixture fixture) throws Exception {
        String quote = "> Quote\nLazy text";
        String text = quote + "\n\nParagraph";
        PsiFile file = MarkdownItTestUtil.addFile(fixture, text);
        processQuotes(file, new TextRange(quote.length(), text.length()));
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(text);
    }

    private static TextRange processQuotes(PsiFile file, TextRange range) throws Exception {
        CodeStyleSettings settings = quoteSettings();
        AtomicReference<TextRange> result = new AtomicReference<>();
        MarkdownItTestUtil.writeWithSettings(
            file.getProject(),
            settings,
            () -> result.set(new BlockQuotePostFormatProcessor().processText(file, range, settings))
        );
        return result.get();
    }

    private static CodeStyleSettings quoteSettings() {
        return MarkdownItTestUtil.settings(values -> values.set(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP, true));
    }

    private static CodeStyleSettings reflowSettings(int rightMargin) {
        return MarkdownItTestUtil.settings(values -> {
            values.set(StandardCodeStyle.RIGHT_MARGIN, rightMargin);
            values.set(StandardCodeStyle.WRAP_ON_TYPING, true);
            values.set(MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS, false);
            values.set(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP, false);
            values.set(MarkdownCodeStyle.FORMAT_TABLES, false);
        });
    }

    private static void checkTwice(CodeInsightTestFixture fixture, String before, String after, CodeStyleSettings settings)
        throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, before);
        assertThat(file.getLanguage()).isSameAs(MarkdownLanguage.INSTANCE);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(after);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).as("formatted again").isEqualTo(after);
    }
}
