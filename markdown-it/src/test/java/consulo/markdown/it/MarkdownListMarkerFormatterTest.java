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

import consulo.application.ReadAction;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.formatter.ListMarkerPostFormatProcessor;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.intellij.plugins.markdown.lang.formatter.settings.OrderedListMarker;
import org.intellij.plugins.markdown.lang.formatter.settings.UnorderedListMarker;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownListImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownListMarkerFormatterTest {
    private static final String LIST_MARKERS_TEXT = """
        * star one
        * star two
            + nested plus

        1. dot one
        2. dot two

        + plus one
        + plus two

        1) paren one
        2) paren two

        * [ ] star open

        1. [x] dot done""";

    @Test
    public void existingMarkersAreKept(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(fixture, UnorderedListMarker.KEEP, OrderedListMarker.KEEP, LIST_MARKERS_TEXT, LIST_MARKERS_TEXT);
    }

    @Test
    public void dashAndParenthesisAreForced(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(fixture, UnorderedListMarker.DASH, OrderedListMarker.PARENTHESIS, LIST_MARKERS_TEXT, """
            - star one
            - star two
                - nested plus

            1) dot one
            2) dot two

            - plus one
            - plus two

            1) paren one
            2) paren two

            - [ ] star open

            1) [x] dot done""");
    }

    @Test
    public void asteriskAndDotAreForced(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(fixture, UnorderedListMarker.ASTERISK, OrderedListMarker.DOT, LIST_MARKERS_TEXT, """
            * star one
            * star two
                * nested plus

            1. dot one
            2. dot two

            * plus one
            * plus two

            1. paren one
            2. paren two

            * [ ] star open

            1. [x] dot done""");
    }

    @Test
    public void forcedPlusKeepsOrderedLists(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(fixture, UnorderedListMarker.PLUS, OrderedListMarker.KEEP, LIST_MARKERS_TEXT, """
            + star one
            + star two
                + nested plus

            1. dot one
            2. dot two

            + plus one
            + plus two

            1) paren one
            2) paren two

            + [ ] star open

            1. [x] dot done""");
    }

    @Test
    public void wholeListInReformattedRangeIsChanged(CodeInsightTestFixture fixture) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, "* first\n* second\n\nText\n\n+ third\n+ fourth");
        TextRange firstLine = new TextRange(0, "* first".length());
        MarkdownItTestUtil.writeWithSettings(
            fixture.getProject(),
            settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP),
            () -> CodeStyleManager.getInstance(fixture.getProject()).reformatText(file, List.of(firstLine))
        );
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo("- first\n- second\n\nText\n\n+ third\n+ fourth");
    }

    @Test
    public void adjacentListsAreSeparatedWhenMarkersAreKept(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(
            fixture,
            UnorderedListMarker.KEEP,
            OrderedListMarker.KEEP,
            "* star\n- dash\n+ plus\n  * nested star\n  - nested dash",
            "* star\n\n- dash\n\n+ plus\n    * nested star\n\n    - nested dash"
        );
    }

    @Test
    public void adjacentListsAreMergedWithoutNewBlankLine(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(
            fixture,
            UnorderedListMarker.DASH,
            OrderedListMarker.PARENTHESIS,
            "* star\n- dash\n+ plus\n  * nested star\n  - nested dash\n\n1. one\n2) two",
            "- star\n- dash\n- plus\n    - nested star\n    - nested dash\n\n1) one\n2) two"
        );
    }

    @Test
    public void adjacentListsAreMerged(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(
            fixture,
            UnorderedListMarker.ASTERISK,
            OrderedListMarker.KEEP,
            "* first\n* second\n\n+ third",
            "* first\n* second\n\n* third"
        );
    }

    @Test
    public void mergedOrderedListsKeepTheirNumbers(CodeInsightTestFixture fixture) throws Exception {
        checkReformat(
            fixture,
            UnorderedListMarker.KEEP,
            OrderedListMarker.DOT,
            "1. one\n2) two\n3. three\n\n1) four\n2) five",
            "1. one\n2. two\n3. three\n\n1. four\n2. five"
        );
    }

    @Test
    public void orderedListsInQuoteAreChanged(CodeInsightTestFixture fixture) throws Exception {
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.KEEP, OrderedListMarker.DOT),
            "> 1. a\n> 2. b\n>\n> 5) c",
            "> 1. a\n> 2. b\n>\n> 5. c"
        );
    }

    @Test
    public void listWithMarkerInDisabledRangeIsKept(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP);
        settings.FORMATTER_TAGS_ENABLED = true;
        checkProcessor(
            fixture,
            settings,
            "* a\n\n  <!-- @formatter:off -->\n\n* b\n\n  <!-- @formatter:on -->\n\n* c\n\nText\n\n+ d",
            "* a\n\n  <!-- @formatter:off -->\n\n* b\n\n  <!-- @formatter:on -->\n\n* c\n\nText\n\n- d"
        );
    }

    @Test
    public void listWithMarkerOnLineOfFormatterOffTagIsKept(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP);
        settings.FORMATTER_TAGS_ENABLED = true;
        checkProcessor(
            fixture,
            settings,
            "* a\n\n* <!-- @formatter:off -->\n\n<!-- @formatter:on -->\n\nText\n\n+ d",
            "* a\n\n* <!-- @formatter:off -->\n\n<!-- @formatter:on -->\n\nText\n\n- d"
        );
    }

    @Test
    public void dashDoesNotMakeThematicBreak(CodeInsightTestFixture fixture) throws Exception {
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP),
            "+ - -\n\n* item",
            "+ - -\n\n- item"
        );
    }

    @Test
    public void asteriskDoesNotMakeThematicBreak(CodeInsightTestFixture fixture) throws Exception {
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.ASTERISK, OrderedListMarker.KEEP),
            "> + * *\n\n+ item",
            "> + * *\n\n* item"
        );
    }

    @Test
    public void nestedAsteriskDoesNotMakeThematicBreak(CodeInsightTestFixture fixture) throws Exception {
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.ASTERISK, OrderedListMarker.KEEP),
            "1. + * *\n\n+ item",
            "1. + * *\n\n* item"
        );
    }

    @Test
    public void outerListIsKeptWhenNestedOneMakesThematicBreak(CodeInsightTestFixture fixture) throws Exception {
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP),
            "* + - -\n* item",
            "* + - -\n* item"
        );
    }

    @Test
    public void thematicBreakOutsideOfReformattedRangeIsNotMade(CodeInsightTestFixture fixture) throws Exception {
        String text = "+ - -\n+ item";
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP),
            text,
            new TextRange("+ - -\n".length(), text.length()),
            text
        );
    }

    @Test
    public void listWhichOnlyTouchesReformattedRangeIsKept(CodeInsightTestFixture fixture) throws Exception {
        String text = "* first\n* second\n\nText";
        checkProcessor(
            fixture,
            settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP),
            text,
            new TextRange("* first\n* second".length(), text.length()),
            text
        );
    }

    @Test
    public void reformattedListIsReturnedAfterMergeWithPreviousOne(CodeInsightTestFixture fixture) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, "- a\n* b\n\nText");
        MarkdownListImpl secondList = ReadAction.compute(
            () -> List.copyOf(PsiTreeUtil.findChildrenOfType(file, MarkdownListImpl.class)).get(1)
        );
        AtomicReference<PsiElement> result = new AtomicReference<>();
        MarkdownItTestUtil.writeWithSettings(
            fixture.getProject(),
            settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP),
            () -> result.set(CodeStyleManager.getInstance(fixture.getProject()).reformat(secondList))
        );
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo("- a\n- b\n\nText");
        assertThat(result.get()).isInstanceOf(MarkdownListImpl.class);
    }

    @Test
    public void codeBlocksAreKept(CodeInsightTestFixture fixture) throws Exception {
        String text = "```\n* not a list\n1) not a list\n```";
        checkReformat(fixture, UnorderedListMarker.DASH, OrderedListMarker.KEEP, text, text);
    }

    @Test
    public void listAfterWrappedQuoteIsChanged(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = settings(UnorderedListMarker.DASH, OrderedListMarker.KEEP);
        CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
        values.set(StandardCodeStyle.RIGHT_MARGIN, 40);
        values.set(MarkdownCodeStyle.WRAP_TEXT_IF_LONG, true);
        values.set(MarkdownCodeStyle.WRAP_TEXT_INSIDE_BLOCKQUOTES, true);
        values.set(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP, true);
        String result = MarkdownItTestUtil.reformat(
            fixture,
            "> The first part of a long quote and the second part of it\n\n* item",
            settings
        );
        assertThat(result).isEqualTo("> The first part of a long quote and the\n> second part of it\n\n- item");
    }

    private static CodeStyleSettings settings(UnorderedListMarker unordered, OrderedListMarker ordered) {
        return MarkdownItTestUtil.settings(values -> {
            values.set(MarkdownCodeStyle.UNORDERED_LIST_MARKER, unordered);
            values.set(MarkdownCodeStyle.ORDERED_LIST_MARKER, ordered);
        });
    }

    private static void checkReformat(
        CodeInsightTestFixture fixture,
        UnorderedListMarker unordered,
        OrderedListMarker ordered,
        String before,
        String after
    ) throws Exception {
        CodeStyleSettings settings = settings(unordered, ordered);
        PsiFile file = MarkdownItTestUtil.addFile(fixture, before);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(after);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).as("formatted again").isEqualTo(after);
    }

    /**
     * Only the processor of the markers is run, because the formatter moves nested list items to lines of their own.
     */
    private static void checkProcessor(CodeInsightTestFixture fixture, CodeStyleSettings settings, String before, String after)
        throws Exception {
        checkProcessor(fixture, settings, before, new TextRange(0, before.length()), after);
    }

    private static void checkProcessor(
        CodeInsightTestFixture fixture,
        CodeStyleSettings settings,
        String before,
        TextRange range,
        String after
    ) throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, before);
        MarkdownItTestUtil.writeWithSettings(
            fixture.getProject(),
            settings,
            () -> new ListMarkerPostFormatProcessor().processText(file, range, settings)
        );
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(after);
    }
}
