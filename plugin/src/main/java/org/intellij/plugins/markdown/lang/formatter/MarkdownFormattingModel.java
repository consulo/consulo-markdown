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

import consulo.document.Document;
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.CommonCodeStyleSettings;
import consulo.language.codeStyle.DocumentBasedFormattingModel;
import consulo.language.codeStyle.FormattingModelWithShiftIndentInsideDocumentRange;
import consulo.language.psi.PsiFile;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.jspecify.annotations.Nullable;

/**
 * Moves the lines of a block without children, such as a fence, in its own way: all of them move by the same number of columns, and
 * whitespace behind the column in which the block started is not touched. It is a part of the text there, a tab in the code of a fence
 * stays a tab.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
final class MarkdownFormattingModel extends DocumentBasedFormattingModel implements FormattingModelWithShiftIndentInsideDocumentRange {
    private final CommonCodeStyleSettings.IndentOptions myIndentOptions;

    MarkdownFormattingModel(Block rootBlock, CodeStyleSettings settings, PsiFile file) {
        super(rootBlock, settings, file);
        myIndentOptions = settings.getIndentOptions(file.getFileType());
    }

    @Override
    public TextRange shiftIndentInsideRange(ASTNode node, TextRange range, int indent) {
        return shiftIndentInsideDocumentRange(getDocument(), node, range, indent);
    }

    /**
     * The first line has its new indentation already.
     */
    @Override
    public TextRange shiftIndentInsideDocumentRange(Document document, @Nullable ASTNode node, TextRange range, int indent) {
        CharSequence text = document.getCharsSequence();
        int start = range.getStartOffset();
        int end = range.getEndOffset();
        int column = MarkdownTextUtil.getColumn(text, MarkdownTextUtil.getLineStart(text, start), start);
        IElementType type = node == null ? null : node.getElementType();
        int textColumn = type == MarkdownElementTypes.LIST_ITEM ? getTextColumn(text, start, end, column) : column;

        StringBuilder result = new StringBuilder(range.getLength());
        int lineEnd = Math.min(MarkdownTextUtil.getLineEnd(text, start), end);
        result.append(text, start, lineEnd);
        while (lineEnd < end) {
            int lineStart = lineEnd + 1;
            result.append('\n');
            lineEnd = Math.min(MarkdownTextUtil.getLineEnd(text, lineStart), end);
            int textStart = MarkdownTextUtil.skipWhitespace(text, lineStart, lineEnd);
            int lineIndent = MarkdownTextUtil.getColumn(text, lineStart, textStart);
            if (isTextBecauseOfIndent(type, lineIndent, column - indent, textColumn - indent)) {
                appendIndent(result, Math.max(lineIndent + indent, textColumn + MarkdownTextUtil.MAX_BLOCK_INDENT + 1));
            }
            else if (lineEnd > lineStart) {
                textStart = appendShiftedIndent(result, text, lineStart, textStart, column, indent, type);
            }
            result.append(text, textStart, lineEnd);
        }
        document.replaceString(start, end, result);
        return TextRange.from(start, result.length());
    }

    /**
     * The text of a list item without children starts after its marker.
     */
    private static int getTextColumn(CharSequence text, int start, int end, int column) {
        int offset = start;
        while (offset < end && !MarkdownTextUtil.isFormatterWhitespace(text.charAt(offset))) {
            offset++;
        }
        return column + MarkdownTextUtil.skipWhitespace(text, offset, end) - start;
    }

    /**
     * A line of a paragraph can look like the start of another block, and be text because it is indented too much. This must not change.
     */
    private static boolean isTextBecauseOfIndent(@Nullable IElementType type, int lineIndent, int oldColumn, int oldTextColumn) {
        if (lineIndent <= MarkdownTextUtil.MAX_BLOCK_INDENT || lineIndent <= oldColumn) {
            return false;
        }
        return type == MarkdownElementTypes.PARAGRAPH || type == MarkdownElementTypes.LIST_ITEM && lineIndent < oldTextColumn;
    }

    /**
     * @param column the new column of the block
     * @return the offset after the whitespace which was replaced
     */
    private int appendShiftedIndent(
        StringBuilder result,
        CharSequence text,
        int lineStart,
        int textStart,
        int column,
        int indent,
        @Nullable IElementType type
    ) {
        int lineIndent = 0;
        int offset = lineStart;
        while (offset < textStart && lineIndent < column - indent) {
            lineIndent = MarkdownTextUtil.getNextColumn(text.charAt(offset), lineIndent);
            offset++;
        }
        // a fence starts in the first column of the list item around it, a line with less indentation would leave the item
        int minIndent = type == MarkdownElementTypes.CODE_FENCE ? column : 0;
        appendIndent(result, Math.max(lineIndent + indent, minIndent));
        return offset;
    }

    private void appendIndent(StringBuilder result, int width) {
        int tabs = myIndentOptions.USE_TAB_CHARACTER ? width / MarkdownTextUtil.MARKDOWN_TAB_SIZE : 0;
        result.repeat('\t', tabs).repeat(' ', width - tabs * MarkdownTextUtil.MARKDOWN_TAB_SIZE);
    }

    @Override
    public String adjustWhiteSpaceInsideDocument(ASTNode node, String whiteSpace) {
        return whiteSpace;
    }
}
