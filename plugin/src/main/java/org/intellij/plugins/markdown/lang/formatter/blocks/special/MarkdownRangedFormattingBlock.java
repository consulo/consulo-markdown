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
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Markdown special formatting block that covers only a range of the text of its node and has no children.
 * <p>
 * Such blocks can be used to split a node into a few formatting blocks by whitespaces (e.g. to split a paragraph into words).
 */
public class MarkdownRangedFormattingBlock extends MarkdownFormattingBlock {
    /**
     * @param range the range in the file
     */
    public MarkdownRangedFormattingBlock(
        ASTNode node,
        TextRange range,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap
    ) {
        super(node, range, values, spacing, alignment, wrap, null);
    }

    /**
     * Creates the block of a node without the whitespace around its text. The block of a node with nothing but whitespace covers the node.
     */
    public static MarkdownRangedFormattingBlock trimmed(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap
    ) {
        TextRange trimmed = MarkdownTextUtil.getTrimmedRange(node.getChars());
        TextRange range = trimmed.isEmpty() ? node.getTextRange() : trimmed.shiftRight(node.getStartOffset());
        return new MarkdownRangedFormattingBlock(node, range, values, spacing, alignment, wrap);
    }

    @Override
    protected List<Block> buildChildren() {
        return List.of();
    }
}
