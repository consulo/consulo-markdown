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
import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.FormattingModelBuilder;
import consulo.language.codeStyle.PostFormatProcessor;
import consulo.language.psi.PsiDocumentManager;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownFile;

import java.util.List;

/**
 * Applies changes, which are computed on one state of the text, to the document of a Markdown file. The files of the dialects are left
 * alone.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
abstract class MarkdownPostFormatProcessor implements PostFormatProcessor {
    /**
     * @param text the text of the file, the same the file was parsed from
     * @return changes with offsets in the text, sorted and not overlapping
     */
    @RequiredReadAction
    protected abstract List<MarkdownTextChange> collectChanges(
        PsiFile file,
        CharSequence text,
        TextRange range,
        CodeStyleSettings settings
    );

    /**
     * @param element any element of a Markdown file except the file
     */
    @RequiredReadAction
    protected abstract List<MarkdownTextChange> collectElementChanges(PsiElement element, CharSequence text, CodeStyleSettings settings);

    /**
     * @see MarkdownFormattingRestriction
     */
    @RequiredReadAction
    static boolean isMarkdown(PsiFile file) {
        return file instanceof MarkdownFile
            && file.getLanguage() == MarkdownLanguage.INSTANCE
            && FormattingModelBuilder.forContext(file) != null;
    }

    @Override
    @RequiredReadAction
    public PsiElement processElement(PsiElement source, CodeStyleSettings settings) {
        PsiFile file = source.getContainingFile();
        if (file == null || !isMarkdown(file)) {
            return source;
        }
        if (source instanceof PsiFile) {
            processText(file, file.getTextRange(), settings);
            return source;
        }
        Document document = file.getViewProvider().getDocument();
        if (document == null) {
            return source;
        }

        PsiDocumentManager documentManager = PsiDocumentManager.getInstance(file.getProject());
        documentManager.commitDocument(document);
        TextRange range = source.getTextRange();
        List<MarkdownTextChange> changes = collectElementChanges(source, document.getText(), settings);
        if (changes.isEmpty()) {
            return source;
        }
        applyChanges(changes, document, documentManager);
        return source.isValid() ? source : findElement(file, source.getClass(), range.grown(getLengthDelta(changes)));
    }

    @Override
    @RequiredReadAction
    public TextRange processText(PsiFile source, TextRange rangeToReformat, CodeStyleSettings settings) {
        if (!isMarkdown(source)) {
            return rangeToReformat;
        }
        Document document = source.getViewProvider().getDocument();
        if (document == null) {
            return rangeToReformat;
        }
        TextRange range = rangeToReformat.intersection(new TextRange(0, document.getTextLength()));
        if (range == null) {
            return rangeToReformat;
        }

        PsiDocumentManager documentManager = PsiDocumentManager.getInstance(source.getProject());
        documentManager.commitDocument(document);
        List<MarkdownTextChange> changes = collectChanges(source, document.getText(), range, settings);
        if (changes.isEmpty()) {
            return rangeToReformat;
        }
        applyChanges(changes, document, documentManager);
        // the next processor has to see what was changed outside of the range
        TextRange changedRange = new TextRange(changes.getFirst().startOffset(), changes.getLast().endOffset());
        return range.union(changedRange).grown(getLengthDelta(changes));
    }

    private static void applyChanges(List<MarkdownTextChange> changes, Document document, PsiDocumentManager documentManager) {
        for (MarkdownTextChange change : changes.reversed()) {
            document.replaceString(change.startOffset(), change.endOffset(), change.text());
        }
        documentManager.commitDocument(document);
    }

    private static int getLengthDelta(List<MarkdownTextChange> changes) {
        int delta = 0;
        for (MarkdownTextChange change : changes) {
            delta += change.getLengthDelta();
        }
        return delta;
    }

    /**
     * A change may replace an element by a new one, or by a part of a bigger one when two lists become one.
     */
    @RequiredReadAction
    private static PsiElement findElement(PsiFile file, Class<? extends PsiElement> elementClass, TextRange range) {
        PsiElement element = file.findElementAt(range.getStartOffset());
        while (element != null && !(element instanceof PsiFile)) {
            if (elementClass.isInstance(element) && element.getTextRange().contains(range)) {
                return element;
            }
            element = element.getParent();
        }
        return file;
    }
}
