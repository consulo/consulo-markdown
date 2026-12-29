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
package org.intellij.plugins.markdown.lang.formatter.settings;

import consulo.language.codeStyle.localize.CodeStyleLocalize;
import consulo.language.codeStyle.property.CodeStyleChoice;
import consulo.language.codeStyle.property.CodeStyleProperty;
import consulo.language.codeStyle.property.CodeStylePropertyGroup;
import consulo.localize.LocalizeValue;
import consulo.markdown.localize.MarkdownLocalize;

import java.util.List;

/**
 * The options of Markdown which the other languages do not have, read by the formatter of Markdown and of its dialects (MDX).
 * <p>
 * A minimum of blank lines had the name of the maximum in the old settings and the other way round, so they are saved under names which
 * have never been used before.
 */
public final class MarkdownCodeStyle {
    public static final CodeStylePropertyGroup GROUP = CodeStylePropertyGroup.create("Markdown");

    private static final int MAX_BLANK_LINES = 10;

    public static final CodeStyleProperty<Integer> MIN_LINES_AROUND_HEADER =
        GROUP.integer("MINIMUM_BLANK_LINES_AROUND_HEADER", 0, MAX_BLANK_LINES)
            .title(MarkdownLocalize.codeStyleAroundHeader())
            .section(CodeStyleLocalize.titleMinimumBlankLines())
            .defaultValue(1)
            .oldName("MAX_LINES_AROUND_HEADER")
            .externalName("min_lines_around_header")
            .build();

    public static final CodeStyleProperty<Integer> MAX_LINES_AROUND_HEADER =
        GROUP.integer("KEEP_BLANK_LINES_AROUND_HEADER", 0, MAX_BLANK_LINES)
            .title(MarkdownLocalize.codeStyleAroundHeader())
            .section(CodeStyleLocalize.titleKeepBlankLines())
            .defaultValue(1)
            .oldName("MIN_LINES_AROUND_HEADER")
            .externalName("max_lines_around_header")
            .build();

    public static final CodeStyleProperty<Integer> MIN_LINES_AROUND_BLOCK_ELEMENTS =
        GROUP.integer("MINIMUM_BLANK_LINES_AROUND_BLOCK_ELEMENTS", 0, MAX_BLANK_LINES)
            .title(MarkdownLocalize.codeStyleAroundBlockElements())
            .section(CodeStyleLocalize.titleMinimumBlankLines())
            .defaultValue(1)
            .oldName("MAX_LINES_AROUND_BLOCK_ELEMENTS")
            .externalName("min_lines_around_block_elements")
            .build();

    public static final CodeStyleProperty<Integer> MAX_LINES_AROUND_BLOCK_ELEMENTS =
        GROUP.integer("KEEP_BLANK_LINES_AROUND_BLOCK_ELEMENTS", 0, MAX_BLANK_LINES)
            .title(MarkdownLocalize.codeStyleAroundBlockElements())
            .section(CodeStyleLocalize.titleKeepBlankLines())
            .defaultValue(1)
            .oldName("MIN_LINES_AROUND_BLOCK_ELEMENTS")
            .externalName("max_lines_around_block_elements")
            .build();

    public static final CodeStyleProperty<Integer> MIN_LINES_BETWEEN_PARAGRAPHS =
        GROUP.integer("MINIMUM_BLANK_LINES_BETWEEN_PARAGRAPHS", 0, MAX_BLANK_LINES)
            .title(MarkdownLocalize.codeStyleBetweenParagraphs())
            .section(CodeStyleLocalize.titleMinimumBlankLines())
            .defaultValue(1)
            .oldName("MAX_LINES_BETWEEN_PARAGRAPHS")
            .externalName("min_lines_between_paragraphs")
            .build();

    public static final CodeStyleProperty<Integer> MAX_LINES_BETWEEN_PARAGRAPHS =
        GROUP.integer("KEEP_BLANK_LINES_BETWEEN_PARAGRAPHS", 0, MAX_BLANK_LINES)
            .title(MarkdownLocalize.codeStyleBetweenParagraphs())
            .section(CodeStyleLocalize.titleKeepBlankLines())
            .defaultValue(1)
            .oldName("MIN_LINES_BETWEEN_PARAGRAPHS")
            .externalName("max_lines_between_paragraphs")
            .build();

    public static final CodeStyleProperty<Boolean> FORCE_ONE_SPACE_BETWEEN_WORDS = GROUP.bool("FORCE_ONE_SPACE_BETWEEN_WORDS")
        .title(MarkdownLocalize.codeStyleForceOneSpaceBetweenWords())
        .section(MarkdownLocalize.codeStyleForceOneSpaceSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> FORCE_ONE_SPACE_AFTER_HEADER_SYMBOL = GROUP.bool("FORCE_ONE_SPACE_AFTER_HEADER_SYMBOL")
        .title(MarkdownLocalize.codeStyleForceOneSpaceAfterHeaderSymbol())
        .section(MarkdownLocalize.codeStyleForceOneSpaceSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> FORCE_ONE_SPACE_AFTER_LIST_BULLET = GROUP.bool("FORCE_ONE_SPACE_AFTER_LIST_BULLET")
        .title(MarkdownLocalize.codeStyleForceOneSpaceAfterListMarker())
        .section(MarkdownLocalize.codeStyleForceOneSpaceSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> FORCE_ONE_SPACE_AFTER_BLOCKQUOTE_SYMBOL =
        GROUP.bool("FORCE_ONE_SPACE_AFTER_BLOCKQUOTE_SYMBOL")
            .title(MarkdownLocalize.codeStyleForceOneSpaceAfterBlockquoteMarker())
            .section(MarkdownLocalize.codeStyleForceOneSpaceSection())
            .defaultValue(true)
            .build();

    public static final CodeStyleProperty<Boolean> USE_FIXED_INDENTS_FOR_SUBLISTS = GROUP.bool("USE_FIXED_INDENTS_FOR_SUBLISTS")
        .title(MarkdownLocalize.codeStyleUseFixedIndentsForSublists())
        .section(LocalizeValue.empty())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> WRAP_TEXT_IF_LONG = GROUP.bool("WRAP_TEXT_IF_LONG")
        .title(MarkdownLocalize.codeStyleWrapTextIfLong())
        .section(CodeStyleLocalize.sectionGeneral())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> WRAP_TEXT_INSIDE_BLOCKQUOTES = GROUP.bool("WRAP_TEXT_INSIDE_BLOCKQUOTES")
        .title(MarkdownLocalize.codeStyleWrapTextInsideBlockquotes())
        .section(CodeStyleLocalize.sectionGeneral())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS = GROUP.bool("KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS")
        .title(MarkdownLocalize.codeStyleKeepLineBreaksInsideTextBlocks())
        .section(MarkdownLocalize.codeStyleWhenReformattingSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> INSERT_QUOTE_ARROWS_ON_WRAP = GROUP.bool("INSERT_QUOTE_ARROWS_ON_WRAP")
        .title(MarkdownLocalize.codeStyleInsertQuoteArrowsOnWrap())
        .section(MarkdownLocalize.codeStyleWhenReformattingSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<Boolean> FORMAT_TABLES = GROUP.bool("FORMAT_TABLES")
        .title(MarkdownLocalize.codeStyleFormatTables())
        .section(MarkdownLocalize.codeStyleWhenReformattingSection())
        .defaultValue(true)
        .build();

    public static final CodeStyleProperty<TableStyle> TABLE_STYLE = GROUP.choice("TABLE_STYLE", List.of(
            new CodeStyleChoice<>(TableStyle.ALIGNED, "aligned", MarkdownLocalize.codeStyleTableStyleAligned()),
            new CodeStyleChoice<>(TableStyle.COMPACT, "compact", MarkdownLocalize.codeStyleTableStyleCompact()),
            new CodeStyleChoice<>(TableStyle.TIGHT, "tight", MarkdownLocalize.codeStyleTableStyleTight())
        ))
        .title(MarkdownLocalize.codeStyleTableStyle())
        .section(MarkdownLocalize.codeStyleWhenReformattingSection())
        .build();

    public static final CodeStyleProperty<UnorderedListMarker> UNORDERED_LIST_MARKER = GROUP.choice("UNORDERED_LIST_MARKER", List.of(
            new CodeStyleChoice<>(UnorderedListMarker.KEEP, "keep", MarkdownLocalize.codeStyleListMarkerKeep()),
            new CodeStyleChoice<>(UnorderedListMarker.ASTERISK, "asterisk", MarkdownLocalize.codeStyleListMarkerForceAsterisk()),
            new CodeStyleChoice<>(UnorderedListMarker.DASH, "dash", MarkdownLocalize.codeStyleListMarkerForceDash()),
            new CodeStyleChoice<>(UnorderedListMarker.PLUS, "plus", MarkdownLocalize.codeStyleListMarkerForcePlus())
        ))
        .title(MarkdownLocalize.codeStyleUnorderedListMarker())
        .section(MarkdownLocalize.codeStyleListMarkersSection())
        .build();

    public static final CodeStyleProperty<OrderedListMarker> ORDERED_LIST_MARKER = GROUP.choice("ORDERED_LIST_MARKER", List.of(
            new CodeStyleChoice<>(OrderedListMarker.KEEP, "keep", MarkdownLocalize.codeStyleListMarkerKeep()),
            new CodeStyleChoice<>(OrderedListMarker.PARENTHESIS, "parenthesis", MarkdownLocalize.codeStyleListMarkerForceParenthesis()),
            new CodeStyleChoice<>(OrderedListMarker.DOT, "dot", MarkdownLocalize.codeStyleListMarkerForceDot())
        ))
        .title(MarkdownLocalize.codeStyleOrderedListMarker())
        .section(MarkdownLocalize.codeStyleListMarkersSection())
        .build();

    private MarkdownCodeStyle() {
    }
}
