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
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.psi.PsiFile;
import consulo.language.psi.PsiUtilCore;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.lang.StringUtil;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownFixedParagraphs;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.intellij.plugins.markdown.lang.psi.impl.MarkdownBlockQuoteImpl;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the lines of quoted paragraphs which have lost their arrows {@code >}, for example because the formatter has wrapped a long line.
 */
final class MarkdownQuoteArrows {
    private MarkdownQuoteArrows() {
    }

    /**
     * @param range only quotes which have a part in it are looked at, quotes inside of lists and of other quotes are not taken on their own
     */
    @RequiredReadAction
    static List<MarkdownTextChange> collectChanges(PsiFile file, CharSequence text, TextRange range, CodeStyleSettings settings) {
        if (!isEnabled(settings)) {
            return List.of();
        }
        List<MarkdownTextChange> changes = new ArrayList<>();
        for (MarkdownBlockQuoteImpl quote : PsiTreeUtil.findChildrenOfType(file, MarkdownBlockQuoteImpl.class)) {
            if (!isNested(quote) && range.intersectsStrict(quote.getTextRange())) {
                collectQuoteChanges(quote, text, changes);
            }
        }
        return removeDisabled(changes, text, settings);
    }

    @RequiredReadAction
    static List<MarkdownTextChange> collectQuoteChanges(MarkdownBlockQuoteImpl quote, CharSequence text, CodeStyleSettings settings) {
        if (!isEnabled(settings)) {
            return List.of();
        }
        List<MarkdownTextChange> changes = new ArrayList<>();
        collectQuoteChanges(quote, text, changes);
        return removeDisabled(changes, text, settings);
    }

    private static List<MarkdownTextChange> removeDisabled(
        List<MarkdownTextChange> changes,
        CharSequence text,
        CodeStyleSettings settings
    ) {
        MarkdownDisabledRanges disabledRanges = MarkdownDisabledRanges.of(text, settings);
        changes.removeIf(change -> !disabledRanges.isEnabled(change));
        return changes;
    }

    @RequiredReadAction
    private static void collectQuoteChanges(MarkdownBlockQuoteImpl quote, CharSequence text, List<MarkdownTextChange> changes) {
        int quoteIndent = 0;
        if (isNested(quote)) {
            int quoteStart = quote.getTextRange().getStartOffset();
            quoteIndent = MarkdownTextUtil.getColumn(text, MarkdownTextUtil.getLineStart(text, quoteStart), quoteStart);
        }
        collectBlockChanges(quote.getNode(), text, quoteIndent + MarkdownTextUtil.MAX_BLOCK_INDENT, changes);
    }

    private static boolean isEnabled(CodeStyleSettings settings) {
        return settings.getValues(MarkdownLanguage.INSTANCE).get(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP);
    }

    @RequiredReadAction
    private static boolean isNested(MarkdownBlockQuoteImpl quote) {
        IElementType parentType = PsiUtilCore.getElementType(quote.getParent());
        return parentType == MarkdownElementTypes.LIST_ITEM || parentType == MarkdownElementTypes.BLOCK_QUOTE;
    }

    private static void collectBlockChanges(ASTNode block, CharSequence text, int maxArrowIndent, List<MarkdownTextChange> changes) {
        for (ASTNode child = block.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            IElementType type = child.getElementType();
            if (type == MarkdownElementTypes.PARAGRAPH) {
                if (!MarkdownFixedParagraphs.isFixed(child)) {
                    collectParagraphChanges(child.getTextRange(), text, maxArrowIndent, changes);
                }
            }
            else if (type == MarkdownElementTypes.BLOCK_QUOTE
                || type == MarkdownElementTypes.LIST_ITEM
                || MarkdownTokenTypeSets.LISTS.contains(type)) {
                collectBlockChanges(child, text, maxArrowIndent, changes);
            }
        }
    }

    /**
     * The parser leaves a line without an arrow in the paragraph it continues. Every such line gets what stands before the first line of
     * the paragraph, with spaces instead of the marker of a list.
     */
    private static void collectParagraphChanges(
        TextRange paragraph,
        CharSequence text,
        int maxArrowIndent,
        List<MarkdownTextChange> changes
    ) {
        int start = paragraph.getStartOffset();
        String prefix = getContinuationPrefix(text.subSequence(MarkdownTextUtil.getLineStart(text, start), start));
        int arrowCount = StringUtil.countChars(prefix, '>');

        int lineBreak = StringUtil.indexOf(text, '\n', start, paragraph.getEndOffset());
        while (lineBreak >= 0) {
            int lineStart = lineBreak + 1;
            int end = StringUtil.skipWhitespaceForward(text, lineStart);
            if (!isArrow(text, end) || MarkdownTextUtil.getColumn(text, lineStart, end) > maxArrowIndent) {
                // the formatter indents a quoted line of a list item, so its arrows are already a part of the text
                for (int i = 0; i < arrowCount && isArrow(text, end); i++) {
                    end = StringUtil.skipWhitespaceForward(text, end + 1);
                }
                if (!StringUtil.equals(text.subSequence(lineStart, end), prefix)) {
                    changes.add(new MarkdownTextChange(lineStart, end, prefix));
                }
            }
            lineBreak = StringUtil.indexOf(text, '\n', lineStart, paragraph.getEndOffset());
        }
    }

    private static String getContinuationPrefix(CharSequence firstLinePrefix) {
        StringBuilder prefix = new StringBuilder(firstLinePrefix.length());
        for (int i = 0; i < firstLinePrefix.length(); i++) {
            char c = firstLinePrefix.charAt(i);
            prefix.append(c == '>' || MarkdownTextUtil.isAnyWhitespace(c) ? c : ' ');
        }
        return prefix.toString();
    }

    private static boolean isArrow(CharSequence text, int offset) {
        return offset < text.length() && text.charAt(offset) == '>';
    }
}
