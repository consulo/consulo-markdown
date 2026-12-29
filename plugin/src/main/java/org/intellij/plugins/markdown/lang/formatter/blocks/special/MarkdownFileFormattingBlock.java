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
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.markdown.MarkdownAstUtil;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownBlocks;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownFormattingBlock;

import java.util.ArrayList;
import java.util.List;

/**
 * The block of the content of a file.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
public final class MarkdownFileFormattingBlock extends MarkdownFormattingBlock {
    private final List<TextRange> myDisabledRanges;

    /**
     * @param disabledRanges the parts of the file in which nothing is changed, the elements with a part in them are not changed at all
     */
    public MarkdownFileFormattingBlock(ASTNode node, CodeStyleValues values, SpacingBuilder spacing, List<TextRange> disabledRanges) {
        super(node, values, spacing, null, null);
        myDisabledRanges = disabledRanges;
    }

    @Override
    protected List<Block> buildChildren() {
        List<ASTNode> allChildren = MarkdownAstUtil.children(myNode);
        List<ASTNode> children = MarkdownBlocks.filterFromWhitespaces(allChildren);
        List<Block> result = new ArrayList<>();
        int index = 0;

        TextRange frontMatterRange = MarkdownFrontMatterFormattingBlock.findRange(myNode, allChildren);
        if (frontMatterRange != null) {
            result.add(new MarkdownFrontMatterFormattingBlock(allChildren.getFirst(), frontMatterRange, myValues, mySpacing));
            while (index < children.size() && children.get(index).getStartOffset() < frontMatterRange.getEndOffset()) {
                index++;
            }
        }

        while (index < children.size()) {
            ASTNode child = children.get(index);
            int disabledEnd = getDisabledEnd(child.getTextRange());
            if (disabledEnd == -1) {
                result.add(MarkdownBlocks.create(child, myValues, mySpacing, null, null, null));
            }
            else {
                while (index + 1 < children.size() && children.get(index + 1).getStartOffset() < disabledEnd) {
                    index++;
                    disabledEnd = Math.max(disabledEnd, getDisabledEnd(children.get(index).getTextRange()));
                }
                TextRange range = child.getTextRange().union(children.get(index).getTextRange());
                result.add(new MarkdownDisabledFormattingBlock(child, range, myValues, mySpacing));
            }
            index++;
        }
        return result;
    }

    /**
     * @return the end of the last disabled part which the range has a part of, {@code -1} if there is none
     */
    private int getDisabledEnd(TextRange range) {
        int result = -1;
        for (TextRange disabledRange : myDisabledRanges) {
            if (disabledRange.intersectsStrict(range)) {
                result = Math.max(result, disabledRange.getEndOffset());
            }
        }
        return result;
    }
}
