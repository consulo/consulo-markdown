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
package org.intellij.plugins.markdown.lang.formatter.blocks;

import consulo.language.ast.IElementType;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.ChildAttributes;
import consulo.language.codeStyle.Indent;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownWrappingFormattingBlock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Finds the position of a new line which is made after a block.
 */
final class MarkdownEditingAligner {
    private MarkdownEditingAligner() {
    }

    static ChildAttributes calculateChildAttributes(@Nullable Block previous) {
        ChildAttributes attributes = previous instanceof MarkdownFormattingBlock ? findAttributes(getLastBlocks(previous)) : null;
        return attributes == null ? new ChildAttributes(Indent.getNoneIndent(), null) : attributes;
    }

    /**
     * @return the chain of last children of the block, the deepest one first, the block itself is the last one
     */
    private static List<Block> getLastBlocks(Block block) {
        List<Block> result = new ArrayList<>();
        Block current = block;
        while (current != null) {
            result.add(0, current);
            List<Block> subBlocks = current.getSubBlocks();
            current = subBlocks.isEmpty() ? null : subBlocks.get(subBlocks.size() - 1);
        }
        return result;
    }

    private static @Nullable ChildAttributes findAttributes(List<Block> chain) {
        ChildAttributes defaultAttributes = null;
        for (Block block : chain) {
            if (!(block instanceof MarkdownFormattingBlock child)) {
                continue;
            }

            ChildAttributes attributes = new ChildAttributes(child.getIndent(), child.getAlignment());
            IElementType type = child.getNode().getElementType();
            if (type == MarkdownElementTypes.BLOCK_QUOTE
                || MarkdownTokenTypeSets.LISTS.contains(type)
                || type == MarkdownElementTypes.PARAGRAPH
                && child instanceof MarkdownWrappingFormattingBlock
                && child.getNode().textContains('\n')) {
                return attributes;
            }

            if (defaultAttributes == null) {
                defaultAttributes = attributes;
            }
        }
        return defaultAttributes;
    }
}
