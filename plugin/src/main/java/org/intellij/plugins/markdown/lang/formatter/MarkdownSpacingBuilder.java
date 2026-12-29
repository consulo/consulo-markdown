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

import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.codeStyle.CodeStyleSettings;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.markdown.MarkdownElementType;
import org.intellij.markdown.MarkdownLanguage;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;

/**
 * Spacing model for Markdown files.
 * <p>
 * It defines which elements should have blank lines around, which should be prepended with spaces and so on.
 * <p>
 * Note that the spacing model works only with the whitespace between blocks. If you need to format something inside an element,
 * you should break it into a few {@link org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownFormattingBlock}s.
 * <p>
 * As a source of inspiration following styleguides were used:
 * <ul>
 * <li><a href="https://github.com/google/styleguide/blob/gh-pages/docguide/style.md">Google Markdown code style</a></li>
 * <li><a href="https://github.com/arcticicestudio/styleguide-markdown">The Arctic Ice Studio Markdown code style</a></li>
 * </ul>
 */
public final class MarkdownSpacingBuilder {
    /**
     * The type of the front matter in the spacing rules. The parser has no element for the front matter, so there is no node with it.
     */
    public static final IElementType FRONT_MATTER = new MarkdownElementType("FRONT_MATTER");

    private MarkdownSpacingBuilder() {
    }

    public static SpacingBuilder create(CodeStyleSettings settings) {
        CodeStyleValues values = settings.getValues(MarkdownLanguage.INSTANCE);
        IElementType file = MarkdownElementTypes.MARKDOWN_FILE;
        TokenSet table = TokenSet.create(MarkdownElementTypes.TABLE);

        int minAroundBlock = values.get(MarkdownCodeStyle.MIN_LINES_AROUND_BLOCK_ELEMENTS);
        int maxAroundBlock = values.get(MarkdownCodeStyle.MAX_LINES_AROUND_BLOCK_ELEMENTS);
        int minAroundHeader = values.get(MarkdownCodeStyle.MIN_LINES_AROUND_HEADER);
        int maxAroundHeader = values.get(MarkdownCodeStyle.MAX_LINES_AROUND_HEADER);
        int minBetweenTableAndHeader = Math.max(minAroundBlock, minAroundHeader);

        SpacingBuilder builder = new SpacingBuilder(settings, MarkdownLanguage.INSTANCE);

        // CODE
        blankLines(builder.aroundInside(MarkdownElementTypes.CODE_FENCE, file), minAroundBlock, maxAroundBlock);
        blankLines(builder.aroundInside(MarkdownElementTypes.CODE_BLOCK, file), minAroundBlock, maxAroundBlock);

        // TABLE
        blankLines(builder.betweenInside(table, MarkdownTokenTypeSets.ATX_HEADERS, file), minBetweenTableAndHeader, maxAroundBlock);
        blankLines(builder.betweenInside(MarkdownTokenTypeSets.ATX_HEADERS, table, file), minBetweenTableAndHeader, maxAroundBlock);
        blankLines(builder.aroundInside(MarkdownElementTypes.TABLE, file), minAroundBlock, maxAroundBlock);

        // LISTS
        // One blank line between lists can't be enforced: for CommonMark one blank line does not break a list, it is a space between items.
        // A forced marker merges adjacent lists of one kind, so a new blank line would make the merged list loose.
        if (values.get(MarkdownCodeStyle.UNORDERED_LIST_MARKER).getBullet() != null) {
            builder.between(MarkdownElementTypes.UNORDERED_LIST, MarkdownElementTypes.UNORDERED_LIST)
                .spacing(0, 0, 1, true, minAroundBlock);
        }
        if (values.get(MarkdownCodeStyle.ORDERED_LIST_MARKER).getDelimiter() != null) {
            builder.between(MarkdownElementTypes.ORDERED_LIST, MarkdownElementTypes.ORDERED_LIST)
                .spacing(0, 0, 1, true, minAroundBlock);
        }
        // a blank line in an item makes the whole list of the item loose, and it is not needed between lists of different kinds
        builder.betweenInside(MarkdownElementTypes.ORDERED_LIST, MarkdownElementTypes.UNORDERED_LIST, MarkdownElementTypes.LIST_ITEM)
            .spacing(0, 0, 1, true, maxAroundBlock);
        builder.betweenInside(MarkdownElementTypes.UNORDERED_LIST, MarkdownElementTypes.ORDERED_LIST, MarkdownElementTypes.LIST_ITEM)
            .spacing(0, 0, 1, true, maxAroundBlock);
        builder.between(MarkdownTokenTypeSets.LISTS, MarkdownTokenTypeSets.LISTS).blankLines(maxAroundBlock);
        builder.aroundInside(MarkdownTokenTypeSets.LISTS, MarkdownElementTypes.LIST_ITEM).blankLines(0);
        // but one blank line around lists can be enforced
        blankLines(builder.aroundInside(MarkdownTokenTypeSets.LISTS, file), minAroundBlock, maxAroundBlock);

        if (values.get(MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_LIST_BULLET)) {
            builder.between(MarkdownTokenTypeSets.LIST_MARKERS, MarkdownElementTypes.PARAGRAPH).spaces(1);
        }

        // HEADINGS
        blankLines(builder.aroundInside(MarkdownTokenTypeSets.ATX_HEADERS, file), minAroundHeader, maxAroundHeader);

        if (values.get(MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_HEADER_SYMBOL)) {
            builder.between(MarkdownTokenTypes.ATX_HEADER, MarkdownTokenTypes.ATX_CONTENT).spaces(1);
        }

        // BLOCK QUOTES
        if (values.get(MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_BLOCKQUOTE_SYMBOL)) {
            builder.after(MarkdownTokenTypes.BLOCK_QUOTE).spaces(1);
        }

        // LINKS
        builder.between(MarkdownElementTypes.LINK_DEFINITION, MarkdownElementTypes.LINK_DEFINITION).blankLines(0);
        builder.before(MarkdownElementTypes.LINK_DEFINITION).blankLines(1);

        // one blank line after the front matter
        builder.after(FRONT_MATTER).blankLines(1);

        // PARAGRAPHS
        blankLines(
            builder.betweenInside(MarkdownElementTypes.PARAGRAPH, MarkdownElementTypes.PARAGRAPH, file),
            values.get(MarkdownCodeStyle.MIN_LINES_BETWEEN_PARAGRAPHS),
            values.get(MarkdownCodeStyle.MAX_LINES_BETWEEN_PARAGRAPHS)
        );

        int spaces = values.get(MarkdownCodeStyle.FORCE_ONE_SPACE_BETWEEN_WORDS) ? 1 : Integer.MAX_VALUE;
        boolean keepLineBreaks = values.get(MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS);
        TokenSet afterText = TokenSet.create(
            MarkdownTokenTypes.TEXT,
            MarkdownElementTypes.STRONG,
            MarkdownElementTypes.EMPH,
            MarkdownElementTypes.STRIKETHROUGH,
            MarkdownElementTypes.CODE_SPAN,
            MarkdownTokenTypes.LPAREN
        );
        builder.between(MarkdownTokenTypes.TEXT, afterText).spacing(1, spaces, 0, keepLineBreaks, 0);
        builder.between(MarkdownElementTypes.CODE_SPAN, MarkdownTokenTypes.TEXT).spacing(1, spaces, 0, keepLineBreaks, 0);
        builder.between(MarkdownTokenTypes.LPAREN, MarkdownTokenTypes.TEXT).spacing(0, 0, 0, keepLineBreaks, 0);

        return builder;
    }

    /**
     * @param min the number of blank lines which there are at least
     * @param max the number of blank lines which are kept
     */
    private static void blankLines(SpacingBuilder.RuleBuilder rule, int min, int max) {
        rule.spacing(0, 0, min + 1, false, max);
    }
}
