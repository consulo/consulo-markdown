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

import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.ast.TokenSet;
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import org.intellij.markdown.MarkdownAstUtil;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.EmphasisFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownQuotedLinesFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownRangedFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownWrappingFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Creates the formatting blocks of the nodes.
 */
public final class MarkdownBlocks {
    private static final TokenSet LINK_LIKE_ELEMENTS = TokenSet.orSet(
        MarkdownTokenTypeSets.LINKS,
        MarkdownTokenTypeSets.REFERENCE_LINK_SET,
        TokenSet.create(MarkdownElementTypes.IMAGE)
    );

    private static final TokenSet HEADERS = TokenSet.orSet(
        MarkdownTokenTypeSets.ATX_HEADERS,
        TokenSet.create(MarkdownElementTypes.SETEXT_1, MarkdownElementTypes.SETEXT_2)
    );

    private static final TokenSet POSSIBLY_BLANK_ELEMENTS =
        TokenSet.orSet(MarkdownTokenTypeSets.WHITE_SPACES, TokenSet.create(MarkdownTokenTypes.ATX_CONTENT));

    /**
     * The first line of an admonition: {@code !!! note "Title"}, {@code ??? note} or {@code ???+ note}.
     */
    private static final Pattern ADMONITION_TITLE =
        Pattern.compile("(?:!!!|\\?\\?\\?\\+?)[ \\t]+[A-Za-z][\\w-]*(?:[ \\t][^\\n]*)?(?=\\n|\\z)");

    private MarkdownBlocks() {
    }

    /**
     * Creates the formatting blocks of a sequence of nodes.
     * <p>
     * Ignores real whitespace nodes, see {@link #filterFromWhitespaces}.
     */
    static List<Block> create(
        List<ASTNode> nodes,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment quoteMarkerAlignment,
        Function<ASTNode, @Nullable Alignment> align
    ) {
        List<Block> result = new ArrayList<>();
        for (ASTNode node : filterFromWhitespaces(nodes)) {
            result.add(create(node, values, spacing, align.apply(node), null, quoteMarkerAlignment));
        }
        return result;
    }

    /**
     * Creates the formatting block of a node. Does not ignore real whitespace nodes.
     *
     * @param quoteMarkerAlignment the alignment of a {@code >} marker in the node, see {@link MarkdownFormattingBlock}
     */
    public static MarkdownFormattingBlock create(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        @Nullable Alignment quoteMarkerAlignment
    ) {
        IElementType type = node.getElementType();
        if (isBlockQuoteMarker(node)) {
            Alignment markerAlignment = quoteMarkerAlignment == null ? alignment : quoteMarkerAlignment;
            return MarkdownRangedFormattingBlock.trimmed(node, values, spacing, markerAlignment, wrap);
        }
        if (MarkdownTokenTypeSets.LIST_MARKERS.contains(type)
            || MarkdownTokenTypeSets.WHITE_SPACES.contains(type)
            || type == MarkdownTokenTypes.TABLE_SEPARATOR) {
            return MarkdownRangedFormattingBlock.trimmed(node, values, spacing, alignment, wrap);
        }
        if (type == MarkdownElementTypes.CODE_FENCE && quoteMarkerAlignment != null && isInsideBlockQuote(node)
            || type == MarkdownElementTypes.LIST_ITEM && MarkdownFixedParagraphs.isFixedItem(node)) {
            return createFixedBlock(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
        }
        if (type == MarkdownElementTypes.CODE_SPAN) {
            Wrap spanWrap = wrap != null
                ? wrap
                : Wrap.createWrap(shouldWrapText(node, values) ? WrapType.NORMAL : WrapType.NONE, false);
            return createFixedBlock(node, values, spacing, alignment, spanWrap, quoteMarkerAlignment);
        }
        if (LINK_LIKE_ELEMENTS.contains(type)) {
            Wrap linkWrap = wrap == null && shouldWrapLinkLikeElement(node, values) ? Wrap.createWrap(WrapType.NORMAL, false) : wrap;
            return new MarkdownFormattingBlock(node, values, spacing, alignment, linkWrap, quoteMarkerAlignment);
        }
        if (MarkdownTokenTypeSets.EMPHASIS_LIKE_ELEMENTS.contains(type)) {
            return new EmphasisFormattingBlock(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
        }
        if (type == MarkdownElementTypes.PARAGRAPH) {
            if (isAdmonition(node)) {
                return new MarkdownRangedFormattingBlock(node, node.getTextRange(), values, spacing, alignment, wrap);
            }
            if (MarkdownFixedParagraphs.isFixed(node)) {
                return createFixedBlock(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
            }
            if (isInsideBlockQuote(node) && !shouldWrapText(node, values)) {
                return new MarkdownFormattingBlock(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
            }
            return new MarkdownWrappingFormattingBlock(node, values, spacing, alignment, wrap, alignment, quoteMarkerAlignment);
        }
        return new MarkdownFormattingBlock(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
    }

    /**
     * Creates the block of a node whose text is not changed. In a quote its lines have markers, which are moved with the ones around them.
     */
    private static MarkdownFormattingBlock createFixedBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        @Nullable Alignment quoteMarkerAlignment
    ) {
        return quoteMarkerAlignment != null && node.textContains('\n') && isInsideBlockQuote(node)
            ? new MarkdownQuotedLinesFormattingBlock(node, values, spacing, alignment, wrap, quoteMarkerAlignment)
            : MarkdownRangedFormattingBlock.trimmed(node, values, spacing, alignment, wrap);
    }

    /**
     * The parser has no admonitions, the title is parsed as a paragraph. The body is a part of this paragraph, or an indented code block
     * after a blank line. Joining or wrapping the lines of the paragraph would break the admonition.
     */
    private static boolean isAdmonition(ASTNode paragraph) {
        ASTNode parent = paragraph.getTreeParent();
        return parent != null
            && parent.getElementType() == MarkdownElementTypes.MARKDOWN_FILE
            && ADMONITION_TITLE.matcher(paragraph.getChars()).lookingAt();
    }

    static boolean isInsideBlockQuote(ASTNode node) {
        return MarkdownAstUtil.getParentOfType(node, MarkdownElementTypes.BLOCK_QUOTE) != null;
    }

    public static boolean shouldWrapText(ASTNode node, CodeStyleValues values) {
        return values.get(MarkdownCodeStyle.WRAP_TEXT_IF_LONG)
            && !isOrIsInside(node, HEADERS)
            && (values.get(MarkdownCodeStyle.WRAP_TEXT_INSIDE_BLOCKQUOTES) || !isInsideBlockQuote(node));
    }

    /**
     * A link-like element gets a wrap only inside a paragraph, after a whitespace of the same paragraph.
     * A link-like element inside another one gets no wrap.
     * In a paragraph of a list item, it also needs at least two words before it in the same paragraph.
     */
    private static boolean shouldWrapLinkLikeElement(ASTNode node, CodeStyleValues values) {
        if (!shouldWrapText(node, values) || isOrIsInside(node.getTreeParent(), LINK_LIKE_ELEMENTS)) {
            return false;
        }
        ASTNode paragraph = MarkdownAstUtil.getParentOfType(node, MarkdownElementTypes.PARAGRAPH);
        if (paragraph == null || node.getStartOffset() == paragraph.getStartOffset()) {
            return false;
        }
        if (MarkdownAstUtil.getParentOfType(paragraph, MarkdownElementTypes.LIST_ITEM) == null) {
            return true;
        }
        CharSequence textBefore = paragraph.getChars().subSequence(0, node.getStartOffset() - paragraph.getStartOffset());
        return MarkdownTextUtil.hasSeveralWords(textBefore);
    }

    /**
     * A line break before a block which has no whitespace before it would be a new space in the text, so such a block is never wrapped.
     * <p>
     * Only a word after an emphasis which does not fit into a line of its own goes to the next line, when the lines of a text are made new.
     */
    static @Nullable Wrap adjustWrap(@Nullable Wrap wrap, ASTNode node, TextRange range, CodeStyleValues values) {
        if (wrap == null || !isGluedToPreviousText(node, range.getStartOffset())) {
            return wrap;
        }
        boolean isLongWordAfterEmphasis = node.getElementType() == MarkdownTokenTypes.TEXT
            && node.getTreePrev() != null
            && MarkdownTokenTypeSets.EMPHASIS_LIKE_ELEMENTS.contains(node.getTreePrev().getElementType())
            && range.getLength() > values.get(StandardCodeStyle.RIGHT_MARGIN)
            && !values.get(MarkdownCodeStyle.KEEP_LINE_BREAKS_INSIDE_TEXT_BLOCKS);
        return isLongWordAfterEmphasis ? wrap : Wrap.createWrap(WrapType.NONE, false);
    }

    private static boolean isGluedToPreviousText(ASTNode node, int offset) {
        int offsetInNode = offset - node.getStartOffset();
        if (offsetInNode > 0) {
            return !MarkdownTextUtil.isFormatterWhitespace(node.getChars().charAt(offsetInNode - 1));
        }
        ASTNode leaf = getPreviousLeaf(node);
        while (leaf != null && leaf.getTextLength() == 0) {
            leaf = getPreviousLeaf(leaf);
        }
        return leaf != null && !MarkdownTextUtil.isFormatterWhitespace(leaf.getChars().charAt(leaf.getTextLength() - 1));
    }

    /**
     * @return the column in which the text of the node starts, for the structure of the document
     */
    static int getColumn(ASTNode node) {
        CharSequence text = node.getChars();
        StringBuilder line = new StringBuilder().append(text, 0, MarkdownTextUtil.skipWhitespace(text, 0, text.length()));
        for (ASTNode leaf = getPreviousLeaf(node); leaf != null && line.indexOf("\n") < 0; leaf = getPreviousLeaf(leaf)) {
            line.insert(0, leaf.getChars());
        }
        return MarkdownTextUtil.getColumn(line, line.lastIndexOf("\n") + 1, line.length());
    }

    public static int getOuterQuoteColumn(ASTNode node) {
        ASTNode quote = null;
        for (ASTNode parent = node.getTreeParent(); parent != null; parent = parent.getTreeParent()) {
            if (parent.getElementType() == MarkdownElementTypes.BLOCK_QUOTE) {
                quote = parent;
            }
        }
        return quote == null ? 0 : getColumn(quote);
    }

    private static @Nullable ASTNode getPreviousLeaf(ASTNode node) {
        ASTNode current = node;
        while (current != null && current.getTreePrev() == null) {
            current = current.getTreeParent();
        }
        if (current == null) {
            return null;
        }
        current = current.getTreePrev();
        while (current.getLastChildNode() != null) {
            current = current.getLastChildNode();
        }
        return current;
    }

    /**
     * The first marker of a block quote and the markers in a paragraph are tokens of their own. The markers of the following lines between
     * other elements are only the text of whitespace nodes. When the quote is indented by more than three columns, as in a nested list, the
     * lexer takes them for text.
     */
    public static boolean isBlockQuoteMarker(ASTNode node) {
        IElementType type = node.getElementType();
        return type == MarkdownTokenTypes.BLOCK_QUOTE
            || MarkdownTokenTypeSets.WHITE_SPACES.contains(type) && node.textContains('>')
            || type == MarkdownTokenTypes.GT && isFirstInLine(node) && isInsideBlockQuote(node);
    }

    private static boolean isFirstInLine(ASTNode node) {
        ASTNode previous = node.getTreePrev();
        while (previous != null && MarkdownTokenTypeSets.WHITE_SPACES.contains(previous.getElementType())) {
            if (previous.textContains('\n')) {
                return true;
            }
            previous = previous.getTreePrev();
        }
        return false;
    }

    static boolean isOrIsInside(@Nullable ASTNode node, TokenSet types) {
        for (ASTNode current = node; current != null; current = current.getTreeParent()) {
            if (types.contains(current.getElementType())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Leaves out real whitespace nodes, also the blank content of an empty header, a new space would come before it otherwise.
     * The parser also puts text which is no whitespace into whitespace nodes: a {@code >} marker, the {@code :} of a link definition.
     * Such nodes stay.
     */
    public static List<ASTNode> filterFromWhitespaces(List<ASTNode> nodes) {
        List<ASTNode> result = new ArrayList<>(nodes.size());
        for (ASTNode node : nodes) {
            if (!POSSIBLY_BLANK_ELEMENTS.contains(node.getElementType()) || !MarkdownTextUtil.isBlank(node.getChars())) {
                result.add(node);
            }
        }
        return result;
    }
}
