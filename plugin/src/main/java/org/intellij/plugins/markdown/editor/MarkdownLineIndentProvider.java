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
package org.intellij.plugins.markdown.editor;

import consulo.annotation.component.ExtensionImpl;
import consulo.document.Document;
import consulo.language.Language;
import consulo.language.codeStyle.CodeStyleManager;
import consulo.language.codeStyle.FormattingMode;
import consulo.language.codeStyle.lineIndent.LineIndentProvider;
import consulo.language.codeStyle.lineIndent.SemanticEditorPositionFactory;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiFile;
import consulo.project.Project;
import org.intellij.markdown.MarkdownLanguage;
import org.jspecify.annotations.Nullable;

/**
 * A new line of a Markdown file keeps the indent the editor has given to it, the one of the line before. The indent is a part of the
 * text there: with another one the line leaves its list item or becomes a code block, so the formatter is not asked for it.
 * <p>
 * Markdown inside of a file of another language gets the indent from the formatter of that file.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
@ExtensionImpl
public class MarkdownLineIndentProvider implements LineIndentProvider {
    @Override
    public @Nullable String getLineIndent(
        Project project,
        Document document,
        SemanticEditorPositionFactory factory,
        Language language,
        int offset
    ) {
        PsiDocumentManager documentManager = PsiDocumentManager.getInstance(project);
        PsiFile file = documentManager.getPsiFile(document);
        if (file == null || isInMarkdownFile(project, file)) {
            return DO_NOT_ADJUST;
        }

        documentManager.commitDocument(document);
        return CodeStyleManager.getInstance(project).getLineIndent(file, offset, FormattingMode.ADJUST_INDENT_ON_ENTER);
    }

    private static boolean isInMarkdownFile(Project project, PsiFile file) {
        PsiFile topLevelFile = InjectedLanguageManager.getInstance(project).getTopLevelFile(file);
        return topLevelFile != null && topLevelFile.getLanguage() == MarkdownLanguage.INSTANCE;
    }

    @Override
    public boolean isSuitableFor(@Nullable Language language) {
        return language == MarkdownLanguage.INSTANCE;
    }

    @Override
    public boolean isIndentPartOfText() {
        return true;
    }
}
