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
import consulo.codeEditor.Editor;
import consulo.codeEditor.EditorFactory;
import consulo.codeEditor.impl.internal.action.EnterAction;
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.it.CodeInsightTestFixture;
import consulo.it.HeadlessProjectExtension;
import consulo.it.HeadlessUIThread;
import consulo.language.Language;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.lineIndent.LineIndentProvider;
import consulo.language.editor.util.PsiUtilBase;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.util.lang.CharArrayUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A new line keeps the indent of the line before, and nothing but Reformat Code moves the existing lines. That is how Markdown was typed
 * before it had a formatter.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
@ExtendWith(HeadlessProjectExtension.class)
public class MarkdownEnterTest {
    private static final String CARET = "<caret>";

    @Test
    public void paragraph(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "some text<caret>\n", "some text\n<caret>\n");
        checkEnter(fixture, "some <caret>text\n", "some \n<caret>text\n");
        checkEnter(fixture, "some text\nand more<caret>", "some text\nand more\n<caret>");
        checkEnter(fixture, "  some text<caret>\n", "  some text\n  <caret>\n");
    }

    @Test
    public void listItem(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "* item<caret>\n", "* item\n<caret>\n");
        checkEnter(fixture, "* item\n* it<caret>em\n* item\n", "* item\n* it\n<caret>em\n* item\n");
        checkEnter(fixture, "1. item<caret>", "1. item\n<caret>");
    }

    @Test
    public void nestedListItem(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "* item\n  * nested<caret>\n", "* item\n  * nested\n  <caret>\n");
        checkEnter(fixture, "* item\n  * nested<caret>\n* item\n", "* item\n  * nested\n  <caret>\n* item\n");
        checkEnter(fixture, "* item\n  * nes<caret>ted\n", "* item\n  * nes\n  <caret>ted\n");
        checkEnter(fixture, "* item\n\t* nested<caret>\n", "* item\n\t* nested\n\t<caret>\n");
        checkEnter(fixture, "1. item\n   1. nested<caret>", "1. item\n   1. nested\n   <caret>");
    }

    @Test
    public void secondParagraphOfListItem(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "* item\n\n  second<caret>\n", "* item\n\n  second\n  <caret>\n");
        checkEnter(fixture, "* item\n\n  sec<caret>ond\n* item\n", "* item\n\n  sec\n  <caret>ond\n* item\n");
        checkEnter(fixture, "* item\n\n  second\n<caret>\n* item\n", "* item\n\n  second\n\n<caret>\n* item\n");
    }

    @Test
    public void indentedCodeBlock(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "text\n\n    code<caret>\n", "text\n\n    code\n    <caret>\n");
        checkEnter(
            fixture,
            "text\n\n    code\n        deeper<caret>\n    code\n",
            "text\n\n    code\n        deeper\n        <caret>\n    code\n"
        );
        checkEnter(fixture, "text\n\n    first <caret>second", "text\n\n    first \n    <caret>second");
    }

    @Test
    public void codeFence(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "```\nif {\n    code<caret>\n}\n```\n", "```\nif {\n    code\n    <caret>\n}\n```\n");
        checkEnter(fixture, "```<caret>\n```\n", "```\n<caret>\n```\n");
        checkEnter(fixture, "* item\n  ```\n  code<caret>\n  ```\n", "* item\n  ```\n  code\n  <caret>\n  ```\n");
        checkEnter(fixture, "```\n    not closed<caret>", "```\n    not closed\n    <caret>");
    }

    /**
     * The code of this fence is Markdown again, with a document of its own.
     */
    @Test
    public void codeFenceWithLanguage(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "```markdown\n* item\n  * nested<caret>\n```\n", "```markdown\n* item\n  * nested\n  <caret>\n```\n");
    }

    @Test
    public void blockQuote(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "> quote<caret>\n", "> quote\n<caret>\n");
        checkEnter(fixture, "> quo<caret>te\n> second\n", "> quo\n<caret>te\n> second\n");
        checkEnter(fixture, "* item\n  > quote<caret>\n", "* item\n  > quote\n  <caret>\n");
    }

    @Test
    public void tableRow(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "| a | b |\n|---|---|\n| 1 | 2 |<caret>\n", "| a | b |\n|---|---|\n| 1 | 2 |\n<caret>\n");
        checkEnter(fixture, "| a | b |\n|---|---|\n| 1 |<caret> 2 |\n", "| a | b |\n|---|---|\n| 1 |\n <caret>2 |\n");
        checkEnter(
            fixture,
            "* item\n\n  | a | b |\n  |---|---|\n  | 1 | 2 |<caret>\n",
            "* item\n\n  | a | b |\n  |---|---|\n  | 1 | 2 |\n  <caret>\n"
        );
    }

    @Test
    public void afterEmptyLine(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "text\n\n<caret>\n", "text\n\n\n<caret>\n");
        checkEnter(fixture, "* item\n  * nested\n\n<caret>\n", "* item\n  * nested\n\n\n<caret>\n");
        checkEnter(fixture, "* item\n  * nested\n  <caret>\n", "* item\n  * nested\n  \n  <caret>\n");
        checkEnter(fixture, "<caret>", "\n<caret>");
        checkEnter(fixture, "    <caret>", "    \n    <caret>");
    }

    /**
     * The line is moved down with its indent.
     */
    @Test
    public void startOfIndentedLine(CodeInsightTestFixture fixture) throws Exception {
        checkEnter(fixture, "* item\n<caret>  * nested\n", "* item\n\n<caret>  * nested\n");
        checkEnter(fixture, "* item\n  <caret>* nested\n", "* item\n  \n  <caret>* nested\n");
        checkEnter(fixture, "text\n\n<caret>    code\n", "text\n\n\n<caret>    code\n");
        checkEnter(fixture, "text\n\n  <caret>  code\n", "text\n\n  \n  <caret>  code\n");
    }

    /**
     * Paste, moving and joining of lines, live templates and typed parentheses ask for the indents of the lines they have changed. An
     * indent which is adjusted to the formatter moves a nested list, whose neighbours stay, into another list.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "* item\n  * nested\n    * deeper\n  * nested\n",
        "1. item\n   * nested\n\n   second paragraph\n",
        "* item\n    lazy text\n   * not nested as the formatter does it\n",
        "text\n\n     code\n       deeper\n",
        "  text\n    (text in parentheses)\n",
        "* item\n  ```\n   code\n  ```\n",
        "> quote\n  lazy text\n",
        "text\n  "
    })
    public void linesAreMovedOnlyByReformat(String text, CodeInsightTestFixture fixture) throws Exception {
        Project project = fixture.getProject();
        CodeStyleManager codeStyleManager = CodeStyleManager.getInstance(project);
        PsiFile file = MarkdownItTestUtil.addFile(fixture, text);
        Document document = MarkdownItTestUtil.getDocument(file);

        MarkdownItTestUtil.write(project, () -> codeStyleManager.adjustLineIndent(file, new TextRange(0, text.length())));
        assertThat(MarkdownItTestUtil.getText(file)).as("lines of a range").isEqualTo(text);

        for (int line = 0; line < ReadAction.compute(document::getLineCount); line++) {
            int lineStart = document.getLineStartOffset(line);
            int textStart = CharArrayUtil.shiftForward(text, lineStart, " \t");
            MarkdownItTestUtil.write(project, () -> {
                codeStyleManager.adjustLineIndent(file, lineStart);
                codeStyleManager.adjustLineIndent(file, textStart);
                codeStyleManager.adjustLineIndent(document, lineStart);
            });
            assertThat(MarkdownItTestUtil.getText(file)).as("line %s", line).isEqualTo(text);
        }
    }

    private static void checkEnter(CodeInsightTestFixture fixture, String before, String after) throws Exception {
        int caret = before.indexOf(CARET);
        PsiFile file = MarkdownItTestUtil.addFile(fixture, before.replace(CARET, ""));
        Project project = fixture.getProject();
        Document document = MarkdownItTestUtil.getDocument(file);
        Editor editor = HeadlessUIThread.compute(() -> EditorFactory.getInstance().createEditor(document, project));
        try {
            MarkdownItTestUtil.writeWithSettings(project, new CodeStyleSettings(), () -> {
                editor.getCaretModel().moveToOffset(caret);
                pressEnter(project, editor);
            });
            String result = HeadlessUIThread.compute(
                () -> new StringBuilder(document.getText()).insert(editor.getCaretModel().getOffset(), CARET).toString()
            );
            assertThat(result).as("Enter in: %s", before).isEqualTo(after);
        }
        finally {
            HeadlessUIThread.run(() -> EditorFactory.getInstance().releaseEditor(editor));
        }
    }

    /**
     * The steps of the Enter handler of the IDE, which the headless application does not have.
     */
    private static void pressEnter(Project project, Editor editor) {
        Document document = editor.getDocument();
        int caret = editor.getCaretModel().getOffset();
        CharSequence text = document.getImmutableCharSequence();
        Language language = PsiUtilBase.getLanguageInEditor(editor, project);
        EnterAction.insertNewLineAtCaret(editor);
        if (isInIndentOfTextLine(text, caret)) {
            return;
        }

        int offset = CharArrayUtil.shiftForward(document.getCharsSequence(), caret + 1, " \t");
        if (offset >= document.getTextLength() || document.getCharsSequence().charAt(offset) == '\n') {
            offset = editor.getCaretModel().getOffset();
        }
        LineIndentProvider provider = LineIndentProvider.findLineIndentProvider(language);
        String indent = provider == null ? null : provider.getLineIndent(
            project,
            document,
            (position, mapper) -> {
                throw new UnsupportedOperationException();
            },
            language,
            offset
        );
        if (indent == null) {
            editor.getCaretModel().moveToOffset(offset);
            CodeStyleManager.getInstance(project).scheduleIndentAdjustment(document, offset);
        }
        else if (indent == LineIndentProvider.DO_NOT_ADJUST) {
            editor.getCaretModel().moveToOffset(offset);
        }
        else {
            int lineStart = document.getLineStartOffset(document.getLineNumber(offset));
            int lineIndentEnd = CharArrayUtil.shiftForward(document.getCharsSequence(), lineStart, " \t");
            document.replaceString(lineStart, lineIndentEnd, indent);
            editor.getCaretModel().moveToOffset(lineStart + indent.length());
        }
    }

    private static boolean isInIndentOfTextLine(CharSequence text, int caret) {
        if (caret >= text.length() || text.charAt(caret) == '\n') {
            return false;
        }
        int lineStart = CharArrayUtil.shiftBackward(text, caret, " \t");
        if (lineStart >= 0 && text.charAt(lineStart) != '\n') {
            return false;
        }
        int textStart = CharArrayUtil.shiftForward(text, lineStart + 1, " \t");
        return textStart < text.length() && text.charAt(textStart) != '\n';
    }
}
