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
import consulo.language.codeStyle.ASTBlock;
import consulo.language.codeStyle.AbstractBlock;
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.ChildAttributes;
import consulo.language.codeStyle.Indent;
import consulo.language.codeStyle.Spacing;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.property.CodeStyleValues;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.util.lang.CharArrayUtil;
import consulo.util.lang.StringUtil;
import org.intellij.markdown.MarkdownAstUtil;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.intellij.plugins.markdown.lang.formatter.MarkdownSpacingBuilder;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownDisabledFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownFrontMatterFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.special.MarkdownWrappingFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.settings.MarkdownCodeStyle;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Formatting block of the Markdown formatter.
 * <p>
 * It defines an alignment equal for all blocks on the same line, and a new one for inner lists.
 */
public class MarkdownFormattingBlock extends AbstractBlock {
    private static final TokenSet NON_ALIGNABLE_LIST_ELEMENTS =
        TokenSet.orSet(MarkdownTokenTypeSets.LIST_MARKERS, MarkdownTokenTypeSets.LISTS);
    private static final TokenSet LISTS_AND_ITEMS =
        TokenSet.orSet(MarkdownTokenTypeSets.LISTS, TokenSet.create(MarkdownElementTypes.LIST_ITEM));
    private static final TokenSet INDENTED_ELEMENTS = TokenSet.create(
        MarkdownElementTypes.CODE_FENCE,
        MarkdownTokenTypes.HORIZONTAL_RULE
    );
    private static final TokenSet PARAGRAPHS = TokenSet.create(MarkdownElementTypes.PARAGRAPH);
    private static final TokenSet TABLE_CELLS = TokenSet.create(MarkdownElementTypes.TABLE_CELL);
    private static final TokenSet TEXT_SEPARATED_INLINE_ELEMENTS = TokenSet.create(
        MarkdownElementTypes.EMPH,
        MarkdownElementTypes.STRONG,
        MarkdownElementTypes.STRIKETHROUGH,
        MarkdownElementTypes.CODE_SPAN,
        MarkdownTokenTypes.LPAREN,
        MarkdownTokenTypes.RPAREN
    );

    /**
     * The first line of a paragraph of a block quote which makes an alert of the quote, with its line break.
     */
    private static final Pattern ALERT_TITLE_LINE =
        Pattern.compile("[ \\t]*\\[!(?:NOTE|TIP|IMPORTANT|WARNING|CAUTION)][ \\t]*\\n", Pattern.CASE_INSENSITIVE);

    protected final CodeStyleValues myValues;
    protected final SpacingBuilder mySpacing;
    protected final @Nullable Alignment myQuoteMarkerAlignment;

    private final TextRange myTextRange;
    /**
     * The offset after the title line of an alert, {@code -1} if this is no paragraph with such a line.
     */
    private final int myAlertTextOffset;

    public MarkdownFormattingBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap
    ) {
        this(node, values, spacing, alignment, wrap, null);
    }

    /**
     * @param quoteMarkerAlignment the alignment of a {@code >} marker inside this block. When it is {@code null}, the marker gets
     *                             the alignment of the other children.
     */
    public MarkdownFormattingBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        @Nullable Alignment quoteMarkerAlignment
    ) {
        this(node, computeTextRange(node), values, spacing, alignment, wrap, quoteMarkerAlignment);
    }

    protected MarkdownFormattingBlock(
        ASTNode node,
        TextRange textRange,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        @Nullable Alignment quoteMarkerAlignment
    ) {
        super(node, MarkdownBlocks.adjustWrap(wrap, node, textRange, values), alignment);
        myTextRange = textRange;
        myValues = values;
        mySpacing = spacing;
        myQuoteMarkerAlignment = quoteMarkerAlignment;
        myAlertTextOffset = computeAlertTextOffset(node);
    }

    /**
     * The Markdown lexer folds the leading indentation of a nested list item into its marker (e.g. {@code "  - "}), so the block of a list
     * or of a list item would start inside the indentation of the line. That whitespace is left out here, so the block starts
     * at its real content; otherwise consumers which work with offsets, such as the detection of the indent size,
     * undercount the indent of nested list lines.
     * <p>
     * The spaces before a fence and before a horizontal rule belong to them too. In a block quote a fence has no position of its own.
     */
    private static TextRange computeTextRange(ASTNode node) {
        TextRange range = node.getTextRange();
        if (LISTS_AND_ITEMS.contains(node.getElementType())
            || INDENTED_ELEMENTS.contains(node.getElementType()) && !MarkdownBlocks.isInsideBlockQuote(node)) {
            int leading = CharArrayUtil.shiftForward(node.getChars(), 0, " \t");
            if (leading > 0 && leading < range.getLength()) {
                return new TextRange(range.getStartOffset() + leading, range.getEndOffset());
            }
        }
        return range;
    }

    private static int computeAlertTextOffset(ASTNode node) {
        ASTNode parent = node.getTreeParent();
        if (node.getElementType() != MarkdownElementTypes.PARAGRAPH
            || parent == null
            || parent.getElementType() != MarkdownElementTypes.BLOCK_QUOTE) {
            return -1;
        }
        Matcher matcher = ALERT_TITLE_LINE.matcher(node.getChars());
        return matcher.lookingAt() ? node.getStartOffset() + matcher.end() : -1;
    }

    @Override
    public boolean isLeaf() {
        return getSubBlocks().isEmpty();
    }

    @Override
    public TextRange getTextRange() {
        return myTextRange;
    }

    @Override
    public @Nullable Spacing getSpacing(@Nullable Block child1, Block child2) {
        IElementType type = myNode.getElementType();
        if (type == MarkdownElementTypes.CODE_FENCE || child1 instanceof MarkdownDisabledFormattingBlock) {
            return Spacing.getReadOnlySpacing();
        }
        IElementType type1 = getSpacingType(child1);
        IElementType type2 = getSpacingType(child2);
        // The spaces after a `>` inside a list set the list nesting of that line, and all lines of a fence begin in the same column.
        // They are kept too when the lexer has not found the marker
        if (type1 == MarkdownTokenTypes.BLOCK_QUOTE
            && (LISTS_AND_ITEMS.contains(type)
            || type2 == MarkdownElementTypes.CODE_FENCE
            || ASTBlock.getNode(child1).getElementType() == MarkdownTokenTypes.GT
            || isInQuotedListItem())) {
            return Spacing.getReadOnlySpacing();
        }
        // The indentation of the first element of a list item which begins on the line after the marker makes it a part of the item
        if (type == MarkdownElementTypes.LIST_ITEM
            && MarkdownTokenTypeSets.LIST_MARKERS.contains(type1)
            && !MarkdownTokenTypeSets.LISTS.contains(type2)
            && hasLineBreakBetween(child1, child2)) {
            return Spacing.getReadOnlySpacing();
        }
        if (child1 != null
            && child1.getTextRange().getEndOffset() < myAlertTextOffset
            && child2.getTextRange().getStartOffset() >= myAlertTextOffset) {
            return Spacing.createSpacing(0, 0, 1, true, 0);
        }
        if (child1 != null && type == MarkdownElementTypes.MARKDOWN_FILE && hasMeaningfulBlankLines(child1, type1, child2, type2)) {
            return Spacing.getReadOnlySpacing();
        }
        Spacing result = mySpacing.getSpacing(this, type, type1, type2);
        if (child1 == null) {
            return result;
        }
        if (child1.getTextRange().getEndOffset() == child2.getTextRange().getStartOffset()) {
            return isTextAndInlineElementPair(type1, type2) ? null : result;
        }
        boolean isSpaceAfterParenthesis =
            type1 == MarkdownTokenTypes.LPAREN && type2 == MarkdownTokenTypes.TEXT && !hasLineBreakBetween(child1, child2);
        if ((result == null || isSpaceAfterParenthesis) && MarkdownBlocks.isOrIsInside(myNode, PARAGRAPHS)) {
            // there is whitespace in the text, so at least one space has to stay when a line break is moved
            return Spacing.createSpacing(1, Integer.MAX_VALUE, 0, true, 0);
        }
        return result;
    }

    private boolean isInQuotedListItem() {
        ASTNode item = MarkdownAstUtil.getParentOfType(myNode, MarkdownElementTypes.LIST_ITEM);
        return item != null && MarkdownBlocks.isInsideBlockQuote(item);
    }

    /**
     * In some places our parser does not find the same elements as the others do, and another number of blank lines would change what they
     * find:
     * <ul>
     * <li>our parser ends a list at two blank lines, for the others an indented text after them is still a part of the last item</li>
     * <li>for our parser every list ends a paragraph, for the others only a list with a text which starts with 1</li>
     * <li>our parser has no footnotes, it takes the second line of a footnote for an indented code block after a link definition</li>
     * </ul>
     * A new blank line after a list which ends with a fence without its last line would belong to the code.
     */
    private static boolean hasMeaningfulBlankLines(
        Block child1,
        @Nullable IElementType type1,
        Block child2,
        @Nullable IElementType type2
    ) {
        if (MarkdownTokenTypeSets.LISTS.contains(type1)) {
            return endsWithOpenFence(ASTBlock.getNode(child1)) || StringUtil.countChars(getTextBetween(child1, child2), '\n') > 2
                && MarkdownBlocks.getColumn(ASTBlock.getNode(child2)) > MarkdownBlocks.getColumn(ASTBlock.getNode(child1)) + 1;
        }
        boolean isUnclear = type1 == MarkdownElementTypes.PARAGRAPH
            ? MarkdownTokenTypeSets.LISTS.contains(type2) && !canEndParagraph(ASTBlock.getNode(child2))
            : type1 == MarkdownElementTypes.LINK_DEFINITION && type2 == MarkdownElementTypes.CODE_BLOCK;
        return isUnclear && StringUtil.countChars(getTextBetween(child1, child2), '\n') == 1;
    }

    private static boolean endsWithOpenFence(ASTNode node) {
        ASTNode current = node;
        while (current != null && current.getElementType() != MarkdownElementTypes.CODE_FENCE) {
            current = current.getLastChildNode();
            while (current != null && MarkdownTokenTypeSets.WHITE_SPACES.contains(current.getElementType())) {
                current = current.getTreePrev();
            }
        }
        return current != null && current.findChildByType(MarkdownTokenTypes.CODE_FENCE_END) == null;
    }

    private static boolean canEndParagraph(ASTNode list) {
        ASTNode item = list.findChildByType(MarkdownElementTypes.LIST_ITEM);
        ASTNode marker = item == null ? null : item.findChildByType(MarkdownTokenTypeSets.LIST_MARKERS);
        if (marker == null || MarkdownBlocks.filterFromWhitespaces(MarkdownAstUtil.children(item)).size() == 1) {
            return false;
        }
        return marker.getElementType() != MarkdownTokenTypes.LIST_NUMBER || marker.getText().trim().matches("1[.)]");
    }

    private static boolean hasLineBreakBetween(@Nullable Block child1, Block child2) {
        return child1 != null && getTextBetween(child1, child2).indexOf('\n') >= 0;
    }

    /**
     * @return the text between two children, which is made of the nodes without a block and of the start of the node of the second child
     */
    private static String getTextBetween(Block child1, Block child2) {
        int start = child1.getTextRange().getEndOffset();
        ASTNode node = ASTBlock.getNode(child2);
        StringBuilder result = new StringBuilder();
        int end = child2.getTextRange().getStartOffset();
        while (node != null && end > start) {
            int nodeStart = node.getStartOffset();
            if (nodeStart < end) {
                CharSequence text = node.getChars();
                result.insert(0, text.subSequence(Math.max(start - nodeStart, 0), end - nodeStart));
                end = nodeStart;
            }
            node = node.getTreePrev();
        }
        return result.toString();
    }

    /**
     * @return the type of the block for the rules of the {@link MarkdownSpacingBuilder}
     */
    private static @Nullable IElementType getSpacingType(@Nullable Block block) {
        if (block instanceof MarkdownFrontMatterFormattingBlock) {
            return MarkdownSpacingBuilder.FRONT_MATTER;
        }
        ASTNode node = ASTBlock.getNode(block);
        if (node == null) {
            return null;
        }
        return MarkdownBlocks.isBlockQuoteMarker(node) ? MarkdownTokenTypes.BLOCK_QUOTE : node.getElementType();
    }

    private static boolean isTextAndInlineElementPair(@Nullable IElementType type1, @Nullable IElementType type2) {
        if (type1 == MarkdownTokenTypes.TEXT) {
            return TEXT_SEPARATED_INLINE_ELEMENTS.contains(type2);
        }
        return type2 == MarkdownTokenTypes.TEXT && TEXT_SEPARATED_INLINE_ELEMENTS.contains(type1);
    }

    @Override
    public Indent getIndent() {
        if (!MarkdownTokenTypeSets.LISTS.contains(myNode.getElementType())) {
            return Indent.getNoneIndent();
        }
        ASTNode parentItem = MarkdownAstUtil.getParentOfType(myNode, MarkdownElementTypes.LIST_ITEM, MarkdownElementTypes.BLOCK_QUOTE);
        if (parentItem == null
            || parentItem.getElementType() == MarkdownElementTypes.BLOCK_QUOTE
            || parentItem.findChildByType(MarkdownElementTypes.TABLE) != null) {
            return Indent.getNoneIndent();
        }
        ASTNode listMarker = parentItem.findChildByType(MarkdownTokenTypeSets.LIST_MARKERS);
        if (listMarker == null) {
            return Indent.getNormalIndent();
        }
        int markerWidth = getNewMarkerWidth(listMarker);
        if (myValues.get(MarkdownCodeStyle.USE_FIXED_INDENTS_FOR_SUBLISTS) && markerWidth <= myValues.get(StandardCodeStyle.INDENT_SIZE)) {
            return Indent.getNormalIndent();
        }
        return Indent.getSpaceIndent(markerWidth);
    }

    /**
     * The token of a marker has the indentation of its line and all the spaces after the marker in it. The formatter removes the
     * indentation, and it leaves one space before a paragraph.
     *
     * @return the width of the marker with the spaces after it, as they are written by the formatter
     */
    private int getNewMarkerWidth(ASTNode listMarker) {
        TextRange trimmed = MarkdownTextUtil.getTrimmedRange(listMarker.getChars());
        ASTNode next = listMarker.getTreeNext();
        boolean isBeforeParagraph = next != null && next.getElementType() == MarkdownElementTypes.PARAGRAPH;
        if (isBeforeParagraph && myValues.get(MarkdownCodeStyle.FORCE_ONE_SPACE_AFTER_LIST_BULLET)) {
            return trimmed.getLength() + 1;
        }
        return Math.max(listMarker.getTextLength() - trimmed.getStartOffset(), trimmed.getLength() + 1);
    }

    /**
     * Gets the indent for a new formatting block, which is created when the user starts typing after Enter.
     * In general it defines where to move the caret after Enter. Other changes (for example, adding of {@code >} in a block quote)
     * are not made here.
     */
    @Override
    public ChildAttributes getChildAttributes(int newChildIndex) {
        List<Block> subBlocks = getSubBlocks();
        int previousIndex = newChildIndex - 1;
        Block previous = previousIndex >= 0 && previousIndex < subBlocks.size() ? subBlocks.get(previousIndex) : null;
        return MarkdownEditingAligner.calculateChildAttributes(previous);
    }

    @Override
    protected List<Block> buildChildren() {
        IElementType type = myNode.getElementType();
        // The alignment of a code fence is not supported, and the end of a code fence in a block quote has the marker of the quote in it:
        // the formatter does not look into it
        if (type == MarkdownElementTypes.CODE_FENCE
            || type == MarkdownElementTypes.CODE_SPAN
            || MarkdownBlocks.isOrIsInside(myNode, TABLE_CELLS)) {
            return List.of();
        }
        List<ASTNode> children = MarkdownAstUtil.children(myNode);
        if (type == MarkdownElementTypes.LIST_ITEM) {
            Alignment newAlignment = Alignment.createAlignment();
            boolean hasTableChild = myNode.findChildByType(MarkdownElementTypes.TABLE) != null;
            TokenSet nonAlignable = hasTableChild ? MarkdownTokenTypeSets.LIST_MARKERS : NON_ALIGNABLE_LIST_ELEMENTS;
            return MarkdownBlocks.create(children, myValues, mySpacing, myQuoteMarkerAlignment, child ->
                nonAlignable.contains(child.getElementType()) || MarkdownBlocks.isBlockQuoteMarker(child) ? myAlignment : newAlignment
            );
        }
        if (type == MarkdownElementTypes.PARAGRAPH || type == MarkdownElementTypes.CODE_BLOCK) {
            Alignment childAlignment = getOrCreateAlignment();
            return MarkdownBlocks.create(children, myValues, mySpacing, null, child -> childAlignment);
        }
        if (type == MarkdownElementTypes.BLOCK_QUOTE) {
            return buildBlockQuoteChildren(children);
        }
        return MarkdownBlocks.create(children, myValues, mySpacing, myQuoteMarkerAlignment, child -> myAlignment);
    }

    private List<Block> buildBlockQuoteChildren(List<ASTNode> children) {
        Alignment quoteAlignment = getOrCreateAlignment();
        // a line inside of several quotes begins with the marker of the outer one
        Alignment markerAlignment = myQuoteMarkerAlignment == null ? quoteAlignment : myQuoteMarkerAlignment;
        List<Block> result = new ArrayList<>();
        for (ASTNode child : MarkdownBlocks.filterFromWhitespaces(children)) {
            if (alignsTextOf(child)) {
                Alignment contentAlignment = Alignment.createAlignment();
                result.add(new MarkdownWrappingFormattingBlock(
                    child, myValues, mySpacing, quoteAlignment, null, contentAlignment, markerAlignment
                ));
            }
            else {
                result.add(MarkdownBlocks.create(child, myValues, mySpacing, quoteAlignment, null, markerAlignment));
            }
        }
        return result;
    }

    private Alignment getOrCreateAlignment() {
        return myAlignment == null ? Alignment.createAlignment() : myAlignment;
    }

    /**
     * Tells if the text of a child of this block quote aligns to the column after the {@code >} markers.
     * Only a paragraph that wraps and a quote outside a container other than a block quote get it.
     */
    private boolean alignsTextOf(ASTNode child) {
        return child.getElementType() == MarkdownElementTypes.PARAGRAPH
            && !MarkdownFixedParagraphs.isFixed(child)
            && MarkdownBlocks.shouldWrapText(child, myValues)
            && myValues.get(MarkdownCodeStyle.INSERT_QUOTE_ARROWS_ON_WRAP)
            && isOnlyInsideBlockQuotes();
    }

    private boolean isOnlyInsideBlockQuotes() {
        ASTNode parent = myNode.getTreeParent();
        while (parent != null && parent.getElementType() == MarkdownElementTypes.BLOCK_QUOTE) {
            parent = parent.getTreeParent();
        }
        return parent == null || parent.getElementType() == MarkdownElementTypes.MARKDOWN_FILE;
    }
}
