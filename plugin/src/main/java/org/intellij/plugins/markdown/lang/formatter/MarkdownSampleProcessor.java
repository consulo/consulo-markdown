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
package org.intellij.plugins.markdown.lang.formatter;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiFileFactory;

import java.util.List;

/**
 * Does with the sample of a settings page what the post format processors do with a document.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
public final class MarkdownSampleProcessor {
    private MarkdownSampleProcessor() {
    }

    /**
     * @param formattedFile a file which was already formatted, it is not changed and needs no document
     * @return the text with the arrows of quotes, the markers of lists and the tables of the settings
     */
    @RequiredReadAction
    public static String process(PsiFile formattedFile, CodeStyleSettings settings) {
        // the order of the processors
        List<Step> steps = List.of(
            MarkdownQuoteArrows::collectChanges,
            MarkdownListMarkers::collectChanges,
            MarkdownTableFormatter::collectChanges
        );

        PsiFile file = formattedFile;
        String text = file.getText();
        for (Step step : steps) {
            if (!MarkdownPostFormatProcessor.isMarkdown(file)) {
                return text;
            }
            List<MarkdownTextChange> changes = step.collectChanges(file, text, new TextRange(0, text.length()), settings);
            if (!changes.isEmpty()) {
                text = MarkdownTextChange.applyAll(text, changes);
                PsiFile changedFile = PsiFileFactory.getInstance(file.getProject())
                    .createFileFromText(file.getName(), file.getLanguageVersion(), text, false, true, false);
                if (changedFile == null) {
                    return text;
                }
                file = changedFile;
            }
        }
        return text;
    }

    private interface Step {
        @RequiredReadAction
        List<MarkdownTextChange> collectChanges(PsiFile file, CharSequence text, TextRange range, CodeStyleSettings settings);
    }
}
