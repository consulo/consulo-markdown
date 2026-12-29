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
import consulo.annotation.component.ExtensionImpl;
import consulo.document.util.TextRange;
import consulo.language.codeStyle.LanguageFormattingRestriction;
import consulo.language.file.light.LightVirtualFile;
import consulo.language.inject.InjectedLanguageManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiLanguageInjectionHost;
import consulo.util.lang.Pair;
import consulo.virtualFileSystem.fileType.FileTypeRegistry;
import consulo.virtualFileSystem.fileType.UnknownFileType;
import org.intellij.markdown.MarkdownLanguage;

import java.util.List;

/**
 * The places with Markdown which its formatter does not touch.
 * <ul>
 * <li>The text of a file of a dialect (MDX) is made of Markdown elements. The formatter of Markdown would be found for them, and the
 * indents of lines which the formatter of the dialect leaves alone would be adjusted while typing.</li>
 * <li>Markdown inside of a file of another language, and in a fence. The indents of the file around it are a part of the Markdown text,
 * so a paragraph becomes a code block when the text is indented together with the code around it.</li>
 * </ul>
 *
 * @author VISTALL
 * @since 2026-12-29
 */
@ExtensionImpl
public final class MarkdownFormattingRestriction implements LanguageFormattingRestriction {
    @Override
    @RequiredReadAction
    public boolean isFormatterAllowed(PsiElement context) {
        if (context.getLanguage() == MarkdownLanguage.INSTANCE) {
            PsiFile file = context.getContainingFile();
            return file == null || file.getLanguage() == MarkdownLanguage.INSTANCE && !isFragment(file);
        }
        // a formatter of another language asks with the element around the fragment
        return !(context instanceof PsiLanguageInjectionHost host) || !hasMarkdownFragment(host);
    }

    /**
     * @return {@code true} also for the text of a fence of MDX, which is formatted as a file in memory without the name of a Markdown file
     */
    @RequiredReadAction
    private static boolean isFragment(PsiFile file) {
        if (InjectedLanguageManager.getInstance(file.getProject()).isInjectedFragment(file)) {
            return true;
        }
        return file.getViewProvider().getVirtualFile() instanceof LightVirtualFile
            && FileTypeRegistry.getInstance().getFileTypeByFileName(file.getName()) == UnknownFileType.INSTANCE;
    }

    @RequiredReadAction
    private static boolean hasMarkdownFragment(PsiLanguageInjectionHost host) {
        List<Pair<PsiElement, TextRange>> fragments = InjectedLanguageManager.getInstance(host.getProject()).getInjectedPsiFiles(host);
        if (fragments == null) {
            return false;
        }
        for (Pair<PsiElement, TextRange> fragment : fragments) {
            if (fragment.getFirst().getLanguage() == MarkdownLanguage.INSTANCE) {
                return true;
            }
        }
        return false;
    }
}
