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
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.property.CodeStyleValues;

/**
 * The elements of a file for which the formatter is turned off by tags. The whitespace after them is not changed too.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
public final class MarkdownDisabledFormattingBlock extends MarkdownRangedFormattingBlock {
    /**
     * @param firstNode the first one of the elements
     * @param range     the range of all of them
     */
    MarkdownDisabledFormattingBlock(ASTNode firstNode, TextRange range, CodeStyleValues values, SpacingBuilder spacing) {
        super(firstNode, range, values, spacing, null, null);
    }
}
