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

import consulo.application.ReadAction;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.FormattingContext;
import consulo.language.codeStyle.FormattingModelBuilder;
import consulo.language.codeStyle.internal.FormatterEx;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Objects;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Small documents whose rendered text was changed by the formatter, or which were formatted in another way by a second run.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownFormatterKeepsTextTest {
    /**
     * A line break in a word is a new space in the text.
     */
    @Test
    public void lineIsBrokenAtSpacesOnly(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkFormatted(
            fixture,
            settings,
            "Pages and components of this module are registered with some functions of the engine, which have these names: "
                + "`RegisterFeature`/`AddFeature`(first) are loaded.\n",
            "Pages and components of this module are registered with some functions of the engine, which have these names:\n"
                + "`RegisterFeature`/`AddFeature`(first) are loaded.\n"
        );
        String longLink = "](https://example.com/" + "a".repeat(90) + ")";
        checkFormatted(
            fixture,
            settings,
            "Use the class [`Foo`" + longLink + " here.\n",
            "Use the class\n[`Foo`" + longLink + "\nhere.\n"
        );
        checkFormatted(
            fixture,
            settings,
            "see [**bold text**" + longLink + " and\n",
            "see [**bold\ntext**" + longLink + "\nand\n"
        );
    }

    @Test
    public void parenthesisKeepsSpaceAfterIt(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkStays(fixture, settings, ":( sad\n");
        checkStays(fixture, settings, "see ( foo )\n");
    }

    /**
     * A number with a delimiter begins a list at the start of a line.
     */
    @Test
    public void numberDoesNotStartLine(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = margin(30);
        checkFormatted(fixture, settings, "aaaaaaaaaaaaaaaa bbbbbbbbbbbb 1) word word\n", "aaaaaaaaaaaaaaaa\nbbbbbbbbbbbb 1) word word\n");
        checkFormatted(fixture, settings, "aaaaaaaaaaaaaaaa bbbbbbbbbbbb 1. word word\n", "aaaaaaaaaaaaaaaa\nbbbbbbbbbbbb 1. word word\n");
    }

    /**
     * A line which is indented by four columns or more is a part of the paragraph, whatever is written in it.
     */
    @Test
    public void textWhichLooksLikeBlockStaysText(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkStays(fixture, settings, "Usage:\n    - first\n    - second\n");
        checkStays(fixture, settings, "Usage:\n    1. first\n");
        checkStays(fixture, settings, "Usage:\n    # comment\n");
        checkStays(fixture, settings, "Usage:\n    > quote\n");
        checkStays(fixture, settings, "Usage:\n    ---\n");
        checkStays(fixture, settings, "text\n    ```\n    x\n    ```\n");
        checkStays(fixture, settings, "Usage:\n\t* first\n");
        checkStays(fixture, settings, "- text\n  more\n      - deeper\n");
        checkStays(fixture, settings, "> in\n     > x\n");
        checkFormatted(
            fixture,
            settings,
            "- a\n  - b\n\n    > - x\n    >         - text of x\n",
            "- a\n    - b\n\n      > - x\n      >         - text of x\n"
        );
        checkFormatted(fixture, settings, "   text\n    # comment\n", "text\n    # comment\n");
        checkFormatted(fixture, settings, "- a\n  - b\n        - text of b\n", "- a\n    - b\n          - text of b\n");
        checkFormatted(fixture, settings, "- a\n - b\n  - c\n   - d\n    - text of d\n", "- a\n- b\n- c\n- d\n      - text of d\n");
    }

    @Test
    public void preformattedTextInParagraphStays(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = margin(30);
        checkStays(fixture, settings, "text <pre>a long line of a preformatted  text</pre>\n");
    }

    /**
     * The code of a fence keeps its position to the fence, and its tabs.
     */
    @Test
    public void fenceMovesAsWhole(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkFormatted(
            fixture,
            settings,
            "  - a\n\n     ```python\n     if x:\n         y\n     ```\n",
            "- a\n\n  ```python\n  if x:\n      y\n  ```\n"
        );
        checkFormatted(
            fixture,
            settings,
            "-   a\n\n    ```make\n    all:\n    \tgcc\n    ```\n",
            "- a\n\n  ```make\n  all:\n  \tgcc\n  ```\n"
        );
        checkFormatted(fixture, settings, "5. a\n    ```\n   ---\n\n    b\n    ```\n", "5. a\n   ```\n   ---\n\n   b\n   ```\n");
        checkFormatted(fixture, settings, " * a\n\n  ```\n  x\n  ```\n", "* a\n\n```\nx\n```\n");
        checkFormatted(
            fixture,
            settings,
            "- a\n  - b\n\n    > ```\n    > x\n    > ```\n",
            "- a\n    - b\n\n      > ```\n      > x\n      > ```\n"
        );
        checkStays(fixture, settings, ">```\n>x\n>```\n");
        checkStays(fixture, settings, "> > ```\n> > x  \n> >\n> > ```\n");
    }

    @Test
    public void unfinishedFenceGetsNoNewLines(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkStays(fixture, settings, "- a\n  ```\n  b\nc\n");
    }

    /**
     * The indent of a nested list depends on the marker as it is written by the same run.
     */
    @Test
    public void listIsIndentedAfterNewMarker(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkFormatted(fixture, settings, "   *  a\n      - b\n", "* a\n    - b\n");
        checkFormatted(fixture, settings, "1.   a\n     - b\n", "1. a\n    - b\n");
        checkStays(fixture, settings, "* a\n    1. b\n        * c\n");
    }

    @Test
    public void listIsIndentedAfterNewMarkerWithoutFixedIndents(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = values(values -> values.set(MarkdownCodeStyle.USE_FIXED_INDENTS_FOR_SUBLISTS, false));
        checkFormatted(fixture, settings, "-   a\n    -   b\n", "- a\n  - b\n");
        checkFormatted(fixture, settings, "- - a\n", "-\n  - a\n");
    }

    @Test
    public void quoteMarkersInListsStayInTheirColumn(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkStays(fixture, settings, "- x\n\n  > * a\n  >   b\n");
        checkStays(fixture, settings, "- z\n    - x\n\n      > - a\n      >   b\n");
        checkStays(fixture, settings, "> - > a\n>   > b\n>   >\n>   > c\n");
        checkStays(fixture, settings, "> * a\n>   b\n");
        checkFormatted(fixture, settings, "- z\n  - x\n\n    > - a\n    >   b\n", "- z\n    - x\n\n      > - a\n      >   b\n");
    }

    @Test
    public void quoteMarkersInListsStayInTheirColumnWithoutNewMarkers(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = values(values -> values.set(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP, false));
        checkStays(fixture, settings, "> * a\n>   b\n");
        checkStays(fixture, settings, "> * a\n>   * b\n>     c\n");
    }

    @Test
    public void quotedListFitsIntoMargin(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = margin(20);
        checkStays(fixture, settings, "> * a long item text\n>   which wraps here\n> * b\n");
    }

    /**
     * Our parser and the ones of the web sites do not find the same elements here.
     */
    @Test
    public void blankLinesWhichOtherParsersNeedStay(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkStays(fixture, settings, "in May\n2000. It was\n");
        checkStays(fixture, settings, "text\n*\n");
        checkStays(fixture, settings, "* a\n\n\n    b\n");
        checkStays(fixture, settings, "* a\n\n\n  b\n");
        checkStays(fixture, settings, "[^1]: note\n    more\n");
        checkFormatted(fixture, settings, "in May\n* x\n", "in May\n\n* x\n");
        checkFormatted(fixture, settings, "in May\n1. x\n", "in May\n\n1. x\n");
    }

    /**
     * A blank line between them makes the whole list of the item loose.
     */
    @Test
    public void listsOfDifferentKindsInItemStayTogether(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkFormatted(fixture, settings, "- a\n- b\n  1. c\n    - d\n", "- a\n- b\n    1. c\n    - d\n");
    }

    /**
     * The first cell starts the line, so spaces before it are the indentation of the line.
     */
    @Test
    public void tableWithoutLeadingPipesStaysTable(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        checkFormatted(
            fixture,
            settings,
            "Name | Count\n---:|---\nfirst row | 1\nx | 2\n",
            "Name      | Count\n---------:|-------\nfirst row | 1\nx         | 2\n"
        );
        checkFormatted(fixture, settings, "- Name | Count\n  --- | ---\n  x | 2\n", "- Name | Count\n  -----|-------\n  x    | 2\n");
        checkFormatted(fixture, settings, "a | b\n--- | ---\n1 | 2\n", "a  | b\n---|---\n1  | 2\n");
    }

    @Test
    public void disabledPartStays(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = defaults();
        settings.FORMATTER_TAGS_ENABLED = true;
        String disabledPart = "<!-- @formatter:off -->\n\n1.  aligned   text\n    * kept    as is\n\n<!-- @formatter:on -->\n\n";
        checkFormatted(fixture, settings, disabledPart + "1.  other   text\n", disabledPart + "1. other text\n");
        checkFormatted(
            fixture,
            settings,
            "a   b\n\n- x   y\n\n  <!-- @formatter:off -->\n\n-  z\n\nmore   text\n",
            "a b\n\n- x   y\n\n  <!-- @formatter:off -->\n\n-  z\n\nmore   text\n"
        );
    }

    /**
     * When lines are joined, the editor asks for the spaces between two blocks which have no spaces between them any more.
     */
    @Test
    public void joinedLinesGetDefaultSpaces(CodeInsightTestFixture fixture) throws Exception {
        for (String text : new String[]{"text**bold**", "text*em*", "text`code`", "text(more)", "`code`text"}) {
            PsiFile file = MarkdownItTestUtil.addFile(fixture, text);
            int offset = text.startsWith("text") ? "text".length() : text.indexOf("text");
            int spaces = ReadAction.compute(() -> {
                FormattingModelBuilder builder = Objects.requireNonNull(FormattingModelBuilder.forContext(file));
                return FormatterEx.getInstanceEx()
                    .getSpacingForBlockAtOffset(builder.createModel(FormattingContext.create(file, defaults())), offset);
            });
            assertThat(spaces).as(text).isEqualTo(-1);
        }
    }

    /**
     * The formatter of MDX formats the code of a fence as a file of its own.
     */
    @Test
    public void fenceOfOtherFormatterStays(CodeInsightTestFixture fixture) throws Exception {
        String text = "# Head\ntext   with   spaces\n* a\n| a | bbb |\n|---|---|\n";
        PsiFile file = ReadAction.compute(
            () -> PsiFileFactory.getInstance(fixture.getProject()).createFileFromText("fence.dummy", MarkdownLanguage.INSTANCE, text)
        );
        MarkdownItTestUtil.writeWithSettings(
            fixture.getProject(),
            defaults(),
            () -> CodeStyleManager.getInstance(fixture.getProject()).reformat(file)
        );
        assertThat(ReadAction.compute(file::getText)).isEqualTo(text);
    }

    private static CodeStyleSettings defaults() {
        return values(values -> {
        });
    }

    private static CodeStyleSettings margin(int rightMargin) {
        return values(values -> values.set(StandardCodeStyle.RIGHT_MARGIN, rightMargin));
    }

    private static CodeStyleSettings values(Consumer<CodeStyleValues> change) {
        return MarkdownItTestUtil.settings(change);
    }

    private static void checkStays(CodeInsightTestFixture fixture, CodeStyleSettings settings, String text) throws Exception {
        checkFormatted(fixture, settings, text, text);
    }

    private static void checkFormatted(CodeInsightTestFixture fixture, CodeStyleSettings settings, String before, String after)
        throws Exception {
        PsiFile file = MarkdownItTestUtil.addFile(fixture, before);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).isEqualTo(after);
        MarkdownItTestUtil.reformat(file, settings);
        assertThat(MarkdownItTestUtil.getText(file)).as("formatted again").isEqualTo(after);
        assertThat(MarkdownItTestUtil.render(after)).isEqualTo(MarkdownItTestUtil.render(before));
    }
}
