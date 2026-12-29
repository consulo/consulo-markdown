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

import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.markdown.MarkdownAstUtil;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownBlocks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The block of emphasis, strong emphasis and strikethrough. Its markers stay together with the text next to them.
 */
public final class EmphasisFormattingBlock extends MarkdownWrappingFormattingBlock {
    public EmphasisFormattingBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        @Nullable Alignment quoteMarkerAlignment
    ) {
        super(node, values, spacing, alignment, wrap, alignment, quoteMarkerAlignment);
    }

    @Override
    protected List<Block> buildChildren() {
        Wrap contentWrap = createWrapForChildren(true);
        Wrap noneWrap = Wrap.createWrap(WrapType.NONE, false);
        List<Block> result = new ArrayList<>();
        for (ASTNode child : MarkdownBlocks.filterFromWhitespaces(MarkdownAstUtil.children(myNode))) {
            if (child.getElementType() == MarkdownTokenTypes.TEXT) {
                processTextElement(result, child, contentWrap, true);
            }
            else if (isEmphasisMarker(child)) {
                Wrap firstMarkerWrap = myWrap == null ? contentWrap : myWrap;
                Wrap markerWrap = child.getTreePrev() == null ? firstMarkerWrap : noneWrap;
                result.add(new MarkdownWrappingFormattingBlock(child, myValues, mySpacing, myAlignment, markerWrap));
            }
            else {
                result.add(MarkdownBlocks.create(child, myValues, mySpacing, myAlignment, null, myQuoteMarkerAlignment));
            }
        }
        return result;
    }

    private static boolean isEmphasisMarker(ASTNode node) {
        IElementType type = node.getElementType();
        return type == MarkdownTokenTypes.EMPH || type == MarkdownTokenTypes.TILDE;
    }
}
