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
package org.intellij.plugins.markdown.lang.formatter.blocks.special;

import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.Spacing;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownBlocks;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Several lines in a block quote whose text is not changed, such as a fence. The {@code >} markers in front of the lines move with the
 * marker of the first line, everything after them stays.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
public final class MarkdownQuotedLinesFormattingBlock extends MarkdownFormattingBlock {
    /**
     * @param quoteMarkerAlignment the alignment of the first marker of a line
     */
    public MarkdownQuotedLinesFormattingBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        Alignment quoteMarkerAlignment
    ) {
        super(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
    }

    @Override
    protected List<Block> buildChildren() {
        CharSequence text = myNode.getChars();
        List<Block> result = new ArrayList<>();
        int maxMarkerColumn = MarkdownBlocks.getOuterQuoteColumn(myNode) + MarkdownTextUtil.MAX_BLOCK_INDENT;
        for (int lineStart = 0; lineStart < text.length(); lineStart = MarkdownTextUtil.getLineEnd(text, lineStart) + 1) {
            int lineEnd = MarkdownTextUtil.getLineEnd(text, lineStart);
            int start = MarkdownTextUtil.skipWhitespace(text, lineStart, lineEnd);
            if (lineStart > 0 && isMarker(text, start) && MarkdownTextUtil.getColumn(text, lineStart, start) <= maxMarkerColumn) {
                int textStart = MarkdownTextUtil.skipWhitespace(text, start + 1, lineEnd);
                addChild(result, start, textStart == lineEnd ? lineEnd : start + 1, myQuoteMarkerAlignment);
                start = textStart;
            }
            if (start < lineEnd) {
                addChild(result, start, lineEnd, null);
            }
        }
        return result;
    }

    private void addChild(List<Block> result, int start, int end, @Nullable Alignment alignment) {
        TextRange range = new TextRange(start, end).shiftRight(myNode.getStartOffset());
        result.add(new MarkdownRangedFormattingBlock(myNode, range, myValues, mySpacing, alignment, null));
    }

    private static boolean isMarker(CharSequence text, int offset) {
        return offset < text.length() && text.charAt(offset) == '>';
    }

    @Override
    public Spacing getSpacing(@Nullable Block child1, Block child2) {
        // only the markers have an alignment
        return child2.getAlignment() != null ? Spacing.createSpacing(0, 0, 1, true, 0) : Spacing.getReadOnlySpacing();
    }
}
