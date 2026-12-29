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
package org.intellij.plugins.markdown.lang.formatter;

import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownTableImpl;

import java.util.List;

/**
 * Rewrites the cells of tables in the style of the settings.
 *
 * @see MarkdownTableFormatter
 */
@ExtensionImpl(id = TablePostFormatProcessor.ID, order = "after " + ListMarkerPostFormatProcessor.ID)
public final class TablePostFormatProcessor extends MarkdownPostFormatProcessor {
    static final String ID = "markdownTable";

    @Override
    @RequiredReadAction
    protected List<MarkdownTextChange> collectChanges(PsiFile file, CharSequence text, TextRange range, CodeStyleSettings settings) {
        return MarkdownTableFormatter.collectChanges(file, text, range, settings);
    }

    @Override
    @RequiredReadAction
    protected List<MarkdownTextChange> collectElementChanges(PsiElement element, CharSequence text, CodeStyleSettings settings) {
        return element instanceof MarkdownTableImpl
            ? MarkdownTableFormatter.collectChanges(element.getContainingFile(), text, element.getTextRange(), settings)
            : List.of();
    }
}
