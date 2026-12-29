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
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleValues;

/**
 * A line of a paragraph that looks like an attribute list, such as <code>{.class #id key="value"}</code>.
 * <p>
 * Markdown processors such as Goldmark apply such a line to the element before it.
 * The indentation of the line sets that element: a line with the indentation of a list applies to the list,
 * and a line with the indentation of the text of a list item does not.
 * So the formatter must not change the whitespace around this block.
 * The block has no children, so the formatter also does not wrap the line.
 */
final class MarkdownAttributeLineFormattingBlock extends MarkdownRangedFormattingBlock {
    /**
     * @param range the range of the line in the file, without the whitespace around it
     */
    MarkdownAttributeLineFormattingBlock(ASTNode paragraph, TextRange range, CodeStyleValues values, SpacingBuilder spacing) {
        super(paragraph, range, values, spacing, null, Wrap.createWrap(WrapType.NONE, false));
    }
}
