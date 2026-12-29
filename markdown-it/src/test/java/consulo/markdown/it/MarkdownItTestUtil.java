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

import consulo.application.Application;
import consulo.application.ReadAction;
import consulo.application.WriteAction;
import consulo.application.internal.TransferredWriteActionService;
import consulo.document.Document;
import consulo.it.CodeInsightTestFixture;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CodeStyleSettingsManager;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import consulo.undoRedo.CommandProcessor;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.markdown.parser.MarkdownParserManager;
import org.intellij.plugins.markdown.html.MarkdownToHtmlConverter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author VISTALL
 * @since 2026-12-29
 */
final class MarkdownItTestUtil {
    /**
     * A file of its own for every text, so no test sees the document of another one.
     */
    private static final AtomicInteger ourFileCount = new AtomicInteger();

    private static final Pattern PREFORMATTED_TEXT = Pattern.compile("<pre[ >].*?</pre>", Pattern.DOTALL);
    private static final String BLOCK_TAG =
        "</?(?:body|p|h[1-6]|ul|ol|li|blockquote|table|thead|tbody|tr|td|th|hr|br|div|details|summary)\\b[^>]*>";

    private MarkdownItTestUtil() {
    }

    static boolean hasText(String resourcePath) {
        return MarkdownItTestUtil.class.getResource("/" + resourcePath) != null;
    }

    static String loadText(String resourcePath) throws IOException {
        try (InputStream stream = MarkdownItTestUtil.class.getResourceAsStream("/" + resourcePath)) {
            Objects.requireNonNull(stream, resourcePath);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    static CodeStyleSettings settings(Consumer<CodeStyleValues> change) {
        CodeStyleSettings settings = new CodeStyleSettings();
        change.accept(settings.getValues(MarkdownLanguage.INSTANCE));
        return settings;
    }

    static PsiFile addFile(CodeInsightTestFixture fixture, String text) throws Exception {
        return fixture.addFileToProject("src/file" + ourFileCount.incrementAndGet() + ".md", text);
    }

    /**
     * The whole file is reformatted, as the action does it without a selection.
     */
    static void reformat(PsiFile file, CodeStyleSettings settings) throws Exception {
        writeWithSettings(
            file.getProject(),
            settings,
            () -> CodeStyleManager.getInstance(file.getProject()).reformatText(file, 0, file.getTextLength())
        );
    }

    static String reformat(CodeInsightTestFixture fixture, String text, CodeStyleSettings settings) throws Exception {
        PsiFile file = addFile(fixture, text);
        reformat(file, settings);
        return getText(file);
    }

    static void writeWithSettings(Project project, CodeStyleSettings settings, Runnable action) throws Exception {
        CodeStyleSettingsManager manager = CodeStyleSettingsManager.getInstance(project);
        manager.setTemporarySettings(settings);
        try {
            write(project, action);
        }
        finally {
            manager.dropTemporarySettings();
        }
    }

    /**
     * Runs a command in a write action on the UI thread, with all documents committed at the end.
     */
    static void write(Project project, Runnable action) throws Exception {
        WriteAction.run(() -> Application.get()
            .getInstance(TransferredWriteActionService.class)
            .runOnEdtWithTransferredWriteActionAndWait(() -> CommandProcessor.getInstance().newCommand().project(project).run(() -> {
                action.run();
                PsiDocumentManager.getInstance(project).commitAllDocuments();
            })));
    }

    /**
     * Renders a text as the preview does it. White space is the same for a browser whatever it is made of, except in preformatted text.
     */
    static String render(String text) {
        String html = new MarkdownToHtmlConverter(MarkdownParserManager.FLAVOUR).convertMarkdownToHtml(text);
        StringBuilder result = new StringBuilder();
        Matcher matcher = PREFORMATTED_TEXT.matcher(html);
        int end = 0;
        while (matcher.find()) {
            result.append(collapseWhitespace(html.substring(end, matcher.start()))).append(matcher.group());
            end = matcher.end();
        }
        return result.append(collapseWhitespace(html.substring(end))).toString();
    }

    private static String collapseWhitespace(String html) {
        return html.replaceAll("[ \\t\\n]+", " ").replaceAll(" ?(" + BLOCK_TAG + ") ?", "$1");
    }

    static Document getDocument(PsiFile file) {
        return ReadAction.compute(() -> Objects.requireNonNull(PsiDocumentManager.getInstance(file.getProject()).getDocument(file)));
    }

    static String getText(PsiFile file) {
        Document document = getDocument(file);
        return ReadAction.compute(document::getText);
    }
}
