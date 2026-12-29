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
package org.intellij.plugins.markdown.lang.formatter.blocks.special;

import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The front matter of a file: YAML between two lines {@code ---}, the last one can also be {@code ...}, or TOML between two lines
 * {@code +++}. A line can end with spaces or tabs.
 * <p>
 * The parser does not know it and parses it as horizontal rules, headers, lists and so on. It is no Markdown, so one block without children
 * covers all these nodes and nothing in it is changed.
 */
public final class MarkdownFrontMatterFormattingBlock extends MarkdownRangedFormattingBlock {
    private static final int MIN_DELIMITER_LENGTH = 3;

    /**
     * @param firstNode the first node of the front matter
     * @param range     the range of all its nodes, see {@link #findRange}
     */
    public MarkdownFrontMatterFormattingBlock(ASTNode firstNode, TextRange range, CodeStyleValues values, SpacingBuilder spacing) {
        super(firstNode, range, values, spacing, null, null);
    }

    /**
     * @param file     the node of the content of a file
     * @param children the children of the node
     * @return the range of the front matter without the whitespace after it, extended to the end of the node in which
     * the front matter ends, or {@code null} if there is no front matter
     */
    public static @Nullable TextRange findRange(ASTNode file, List<ASTNode> children) {
        CharSequence text = file.getChars();
        int closingLineEnd = findClosingLineEnd(text);
        if (closingLineEnd == -1) {
            return null;
        }
        int fileStart = file.getStartOffset();
        int end = closingLineEnd;
        for (ASTNode child : children) {
            int childStart = child.getStartOffset() - fileStart;
            if (childStart >= closingLineEnd) {
                break;
            }
            end = Math.max(end, childStart + child.getTextLength());
        }
        return MarkdownTextUtil.getTrimmedRange(text.subSequence(0, end)).shiftRight(fileStart);
    }

    private static int findClosingLineEnd(CharSequence text) {
        int lineEnd = MarkdownTextUtil.getLineEnd(text, 0);
        boolean yaml = isDelimiterLine(text, 0, lineEnd, '-');
        boolean toml = isDelimiterLine(text, 0, lineEnd, '+');
        if (!yaml && !toml) {
            return -1;
        }
        // there is at least one line between the delimiters
        int line = 1;
        while (lineEnd < text.length()) {
            int lineStart = lineEnd + 1;
            lineEnd = MarkdownTextUtil.getLineEnd(text, lineStart);
            if (line > 1) {
                boolean closing = yaml
                    ? isDelimiterLine(text, lineStart, lineEnd, '-') || isDelimiterLine(text, lineStart, lineEnd, '.')
                    : isDelimiterLine(text, lineStart, lineEnd, '+');
                if (closing) {
                    return lineEnd;
                }
            }
            line++;
        }
        return -1;
    }

    private static boolean isDelimiterLine(CharSequence text, int lineStart, int lineEnd, char delimiter) {
        int end = lineStart;
        while (end < lineEnd && text.charAt(end) == delimiter) {
            end++;
        }
        return end - lineStart >= MIN_DELIMITER_LENGTH && MarkdownTextUtil.isBlank(text.subSequence(end, lineEnd));
    }
}
