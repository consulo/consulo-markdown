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
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.impl.internal.ui.CodeStylePreview;
import consulo.language.codeStyle.internal.state.CodeStyleSchemeState;
import consulo.language.codeStyle.internal.state.CodeStyleXml;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.CodeStylePage;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;
import consulo.project.Project;
import consulo.util.jdom.JDOMUtil;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.MarkdownFileType;
import org.intellij.plugins.markdown.lang.formatter.MarkdownSampleProcessor;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.intellij.plugins.markdown.lang.formatter.settings.OrderedListMarker;
import org.intellij.plugins.markdown.lang.formatter.settings.TableStyle;
import org.intellij.plugins.markdown.lang.formatter.settings.UnorderedListMarker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.StringReader;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The options of Markdown: how they are saved, and the samples of the settings page.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownCodeStyleTest {
    /**
     * As the versions before the properties have written it: the minimum of blank lines has the name of the maximum there.
     */
    private static final String OLD_XML = """
        <value version="173">
          <Markdown>
            <option name="MAX_LINES_AROUND_HEADER" value="2" />
            <option name="MIN_LINES_AROUND_HEADER" value="3" />
            <option name="MAX_LINES_AROUND_BLOCK_ELEMENTS" value="4" />
            <option name="MIN_LINES_AROUND_BLOCK_ELEMENTS" value="5" />
            <option name="MAX_LINES_BETWEEN_PARAGRAPHS" value="6" />
            <option name="MIN_LINES_BETWEEN_PARAGRAPHS" value="7" />
            <option name="FORMAT_TABLES" value="false" />
            <option name="WRAP_TEXT_IF_LONG" value="false" />
          </Markdown>
        </value>
        """;

    private static final String SAMPLE = """
        |a|long|
        |-|-|
        |cell|b|

        * star
        * star

        1. one
        2. two
        """;

    private static final String COMPLETED_SAMPLE = """
        | a    | long |
        |------|------|
        | cell | b    |

        - star
        - star

        1) one
        2) two
        """;

    @Test
    public void oldSettingsAreRead() throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        settings.loadState(CodeStyleXml.readScheme(JDOMUtil.load(new StringReader(OLD_XML))));
        CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
        assertThat(values.get(MarkdownCodeStyle.MIN_LINES_AROUND_HEADER)).isEqualTo(2);
        assertThat(values.get(MarkdownCodeStyle.MAX_LINES_AROUND_HEADER)).isEqualTo(3);
        assertThat(values.get(MarkdownCodeStyle.MIN_LINES_AROUND_BLOCK_ELEMENTS)).isEqualTo(4);
        assertThat(values.get(MarkdownCodeStyle.MAX_LINES_AROUND_BLOCK_ELEMENTS)).isEqualTo(5);
        assertThat(values.get(MarkdownCodeStyle.MIN_LINES_BETWEEN_PARAGRAPHS)).isEqualTo(6);
        assertThat(values.get(MarkdownCodeStyle.MAX_LINES_BETWEEN_PARAGRAPHS)).isEqualTo(7);
        assertThat(values.get(MarkdownCodeStyle.FORMAT_TABLES)).isFalse();
        assertThat(values.get(MarkdownCodeStyle.WRAP_TEXT_IF_LONG)).isFalse();
        assertThat(values.get(MarkdownCodeStyle.FORCE_ONE_SPACE_BETWEEN_WORDS)).as("not in the file").isTrue();
    }

    @Test
    public void oldSettingsAreTheSameAfterTheyWereWritten() throws Exception {
        CodeStyleSettings settings = new CodeStyleSettings();
        settings.loadState(CodeStyleXml.readScheme(JDOMUtil.load(new StringReader(OLD_XML))));
        CodeStyleSettings again = new CodeStyleSettings();
        again.loadState(settings.getState());
        assertThat(again).isEqualTo(settings);
        CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
        CodeStyleValues valuesAgain = again.getValues(MarkdownLanguage.INSTANCE);
        for (CodeStyleProperty<?> property : MarkdownCodeStyle.GROUP.getProperties()) {
            assertThat(valuesAgain.get(property)).as(property.getName()).isEqualTo(values.get(property));
        }
    }

    /**
     * A minimum which is read as the old name of the maximum gets lost, or becomes the maximum.
     */
    @Test
    public void singleCountOfBlankLinesIsReadBack() {
        List<CodeStyleProperty<Integer>> counts = List.of(
            MarkdownCodeStyle.MIN_LINES_AROUND_HEADER,
            MarkdownCodeStyle.MAX_LINES_AROUND_HEADER,
            MarkdownCodeStyle.MIN_LINES_AROUND_BLOCK_ELEMENTS,
            MarkdownCodeStyle.MAX_LINES_AROUND_BLOCK_ELEMENTS,
            MarkdownCodeStyle.MIN_LINES_BETWEEN_PARAGRAPHS,
            MarkdownCodeStyle.MAX_LINES_BETWEEN_PARAGRAPHS
        );
        for (CodeStyleProperty<Integer> changed : counts) {
            CodeStyleSettings settings = new CodeStyleSettings();
            settings.loadState(MarkdownItTestUtil.settings(values -> values.set(changed, 3)).getState());
            CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
            for (CodeStyleProperty<Integer> count : counts) {
                assertThat(values.get(count))
                    .as("%s after %s was set", count.getName(), changed.getName())
                    .isEqualTo(count == changed ? 3 : 1);
            }
        }
    }

    @Test
    public void choicesAreWrittenAsWords() {
        CodeStyleSettings settings = listAndTableSettings();
        settings.getValues(MarkdownLanguage.INSTANCE).set(MarkdownCodeStyle.TABLE_STYLE, TableStyle.COMPACT);
        CodeStyleSchemeState state = settings.getState();
        assertThat(state.getGroup("Markdown")).containsOnly(
            Map.entry("TABLE_STYLE", "compact"),
            Map.entry("UNORDERED_LIST_MARKER", "dash"),
            Map.entry("ORDERED_LIST_MARKER", "parenthesis")
        );

        CodeStyleSettings again = new CodeStyleSettings();
        again.loadState(state);
        assertThat(again).isEqualTo(settings);
    }

    @Test
    public void nothingIsWrittenForDefaults() {
        CodeStyleSchemeState state = new CodeStyleSettings().getState();
        assertThat(state.getGroup("Markdown")).isNull();
        assertThat(state.getLanguage("Markdown")).isNull();
    }

    @Test
    public void externalNames() {
        CodeStyleDescription description = CodeStyleDescription.forLanguage(MarkdownLanguage.INSTANCE);
        Map<String, CodeStyleProperty<?>> names = Map.of(
            "min_lines_around_header", MarkdownCodeStyle.MIN_LINES_AROUND_HEADER,
            "max_lines_around_header", MarkdownCodeStyle.MAX_LINES_AROUND_HEADER,
            "min_lines_around_block_elements", MarkdownCodeStyle.MIN_LINES_AROUND_BLOCK_ELEMENTS,
            "max_lines_around_block_elements", MarkdownCodeStyle.MAX_LINES_AROUND_BLOCK_ELEMENTS,
            "min_lines_between_paragraphs", MarkdownCodeStyle.MIN_LINES_BETWEEN_PARAGRAPHS,
            "max_lines_between_paragraphs", MarkdownCodeStyle.MAX_LINES_BETWEEN_PARAGRAPHS,
            "wrap_text_inside_blockquotes", MarkdownCodeStyle.WRAP_TEXT_INSIDE_BLOCKQUOTES,
            "unordered_list_marker", MarkdownCodeStyle.UNORDERED_LIST_MARKER
        );
        names.forEach((name, property) -> assertThat(description.findByExternalName(name)).as(name).isSameAs(property));
    }

    /**
     * The sample of the settings page has no document, so what the processors after the formatter do is done to its text.
     */
    @Test
    public void sampleWithoutDocumentIsCompleted(CodeInsightTestFixture fixture) {
        Project project = fixture.getProject();
        String result = ReadAction.compute(() -> {
            PsiFile file = PsiFileFactory.getInstance(project).createFileFromText("sample.md", MarkdownFileType.INSTANCE, SAMPLE);
            assertThat(PsiDocumentManager.getInstance(project).getCachedDocument(file)).isNull();
            return MarkdownSampleProcessor.process(file, listAndTableSettings());
        });
        assertThat(result).isEqualTo(COMPLETED_SAMPLE);
    }

    @Test
    public void sampleOfPageIsFormatted(CodeInsightTestFixture fixture) {
        String result = ReadAction.compute(() -> CodeStylePreview.format(
            fixture.getProject(),
            MarkdownFileType.INSTANCE,
            "#   Header\n" + SAMPLE,
            listAndTableSettings(),
            MarkdownLanguage.INSTANCE
        ));
        assertThat(result).isEqualTo("# Header\n\n" + COMPLETED_SAMPLE);
    }

    /**
     * The sample of a page is formatted without a document of its own, the result is the same as in the editor.
     */
    @Test
    public void samplesOfPagesAreFormattedAsFiles(CodeInsightTestFixture fixture) throws Exception {
        CodeStyleSettings settings = MarkdownItTestUtil.settings(values -> values.set(StandardCodeStyle.RIGHT_MARGIN, 50));
        for (CodeStylePage page : settings.getValues(MarkdownLanguage.INSTANCE).getDescription().getPages()) {
            String sample = page.getSample().get();
            String shown = ReadAction.compute(() -> CodeStylePreview.format(
                fixture.getProject(),
                MarkdownFileType.INSTANCE,
                sample,
                settings,
                MarkdownLanguage.INSTANCE
            ));

            PsiFile file = MarkdownItTestUtil.addFile(fixture, sample);
            MarkdownItTestUtil.reformat(file, settings);
            assertThat(shown).as(page.getType().id()).isEqualTo(MarkdownItTestUtil.getText(file));
        }
    }

    private static CodeStyleSettings listAndTableSettings() {
        return MarkdownItTestUtil.settings(values -> {
            values.set(MarkdownCodeStyle.UNORDERED_LIST_MARKER, UnorderedListMarker.DASH);
            values.set(MarkdownCodeStyle.ORDERED_LIST_MARKER, OrderedListMarker.PARENTHESIS);
        });
    }
}
