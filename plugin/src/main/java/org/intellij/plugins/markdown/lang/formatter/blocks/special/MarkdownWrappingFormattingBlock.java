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
import consulo.language.ast.IElementType;
import consulo.language.codeStyle.Alignment;
import consulo.language.codeStyle.Block;
import consulo.language.codeStyle.Spacing;
import consulo.language.codeStyle.SpacingBuilder;
import consulo.language.codeStyle.Wrap;
import consulo.language.codeStyle.WrapType;
import consulo.language.codeStyle.property.CodeStyleValues;
import org.intellij.markdown.MarkdownAstUtil;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownBlocks;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownFormattingBlock;
import org.intellij.plugins.markdown.lang.formatter.blocks.MarkdownTextUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown special formatting block that puts all its {@link MarkdownTokenTypes#TEXT} children inside a wrap.
 * <p>
 * Allows wrapping paragraphs around the right margin. So, it kind of emulates reflow formatting for paragraphs.
 */
public class MarkdownWrappingFormattingBlock extends MarkdownFormattingBlock {
    private static final Pattern ATTRIBUTE_LINE = Pattern.compile("\\n[ \\t]*(\\{[^\\n]+})[ \\t]*(?=\\n|\\z)");

    private final @Nullable Alignment myContentAlignment;

    public MarkdownWrappingFormattingBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap
    ) {
        this(node, values, spacing, alignment, wrap, alignment, null);
    }

    /**
     * @param contentAlignment the alignment of the children except the {@code >} markers
     */
    public MarkdownWrappingFormattingBlock(
        ASTNode node,
        CodeStyleValues values,
        SpacingBuilder spacing,
        @Nullable Alignment alignment,
        @Nullable Wrap wrap,
        @Nullable Alignment contentAlignment,
        @Nullable Alignment quoteMarkerAlignment
    ) {
        super(node, values, spacing, alignment, wrap, quoteMarkerAlignment);
        myContentAlignment = contentAlignment;
    }

    @Override
    public @Nullable Spacing getSpacing(@Nullable Block child1, Block child2) {
        // The indentation of an attribute line and the line breaks around it set the element that gets the attributes
        if (child1 instanceof MarkdownAttributeLineFormattingBlock || child2 instanceof MarkdownAttributeLineFormattingBlock) {
            return Spacing.getReadOnlySpacing();
        }
        return super.getSpacing(child1, child2);
    }

    @Override
    protected List<Block> buildChildren() {
        List<ASTNode> children = MarkdownBlocks.filterFromWhitespaces(MarkdownAstUtil.children(myNode));
        List<TextRange> attributeLines = findAttributeLines(children);
        Wrap childWrap = createWrapForChildren(false);
        Wrap noneWrap = Wrap.createWrap(WrapType.NONE, false);
        List<Block> result = new ArrayList<>(children.size());
        int attributeLineIndex = 0;
        ASTNode previous = null;

        for (ASTNode child : children) {
            TextRange attributeLine = attributeLineIndex < attributeLines.size() ? attributeLines.get(attributeLineIndex) : null;
            if (attributeLine != null && attributeLine.contains(child.getTextRange())) {
                if (child.getStartOffset() == attributeLine.getStartOffset()) {
                    result.add(new MarkdownAttributeLineFormattingBlock(myNode, attributeLine, myValues, mySpacing));
                }
                if (child.getTextRange().getEndOffset() == attributeLine.getEndOffset()) {
                    attributeLineIndex++;
                }
            }
            else {
                addChild(result, previous, child, childWrap, noneWrap);
            }
            previous = child;
        }
        return result;
    }

    private void addChild(List<Block> result, @Nullable ASTNode previous, ASTNode child, Wrap childWrap, Wrap noneWrap) {
        IElementType type = child.getElementType();
        IElementType previousType = previous == null ? null : previous.getElementType();
        boolean isAfterMarker = previous == null ? isFirstInContainer() : MarkdownBlocks.isBlockQuoteMarker(previous);
        boolean isAfterOpeningParenthesis = previousType == MarkdownTokenTypes.LPAREN;

        if (type == MarkdownTokenTypes.LPAREN) {
            result.add(new MarkdownFormattingBlock(
                child, myValues, mySpacing, myContentAlignment, isAfterMarker ? noneWrap : childWrap
            ));
        }
        else if (type == MarkdownTokenTypes.TEXT) {
            processTextElement(result, child, childWrap, !isAfterMarker && !isAfterOpeningParenthesis);
        }
        else if (isQuotationMark(type)) {
            result.add(new MarkdownFormattingBlock(
                child, myValues, mySpacing, myContentAlignment, isAfterMarker ? noneWrap : childWrap
            ));
        }
        else if (MarkdownTokenTypeSets.WHITE_SPACES.contains(type)) {
            result.add(new MarkdownFormattingBlock(child, myValues, mySpacing, myAlignment, noneWrap));
        }
        else {
            Wrap wrap = isAfterMarker || isAfterOpeningParenthesis ? noneWrap : null;
            result.add(MarkdownBlocks.create(child, myValues, mySpacing, myContentAlignment, wrap, myQuoteMarkerAlignment));
        }
    }

    private boolean isFirstInContainer() {
        ASTNode parent = myNode.getTreeParent();
        IElementType parentType = parent == null ? null : parent.getElementType();
        return parentType == MarkdownElementTypes.LIST_ITEM || parentType == MarkdownElementTypes.BLOCK_QUOTE;
    }

    private static boolean isQuotationMark(@Nullable IElementType type) {
        return type == MarkdownTokenTypes.SINGLE_QUOTE || type == MarkdownTokenTypes.DOUBLE_QUOTE;
    }

    /**
     * Finds lines that look like attribute lists after the first line of a list item's paragraph.
     * Each range excludes surrounding whitespace and starts and ends at the boundaries of children.
     */
    private List<TextRange> findAttributeLines(List<ASTNode> children) {
        ASTNode parent = myNode.getTreeParent();
        if (myNode.getElementType() != MarkdownElementTypes.PARAGRAPH
            || parent == null
            || parent.getElementType() != MarkdownElementTypes.LIST_ITEM) {
            return List.of();
        }
        List<TextRange> result = new ArrayList<>();
        Matcher matcher = ATTRIBUTE_LINE.matcher(myNode.getChars());
        while (matcher.find()) {
            String line = matcher.group(1);
            if (!isAttributeList(line.substring(1, line.length() - 1))) {
                continue;
            }
            TextRange range = new TextRange(matcher.start(1), matcher.end(1)).shiftRight(myNode.getStartOffset());
            if (isMadeOfChildren(range, children)) {
                result.add(range);
            }
        }
        return result;
    }

    private static boolean isAttributeList(String content) {
        String text = content.substring(MarkdownTextUtil.getTrimmedRange(content).getStartOffset());
        return text.startsWith(".") || text.startsWith("#") || text.indexOf('=') > 0;
    }

    private static boolean isMadeOfChildren(TextRange range, List<ASTNode> children) {
        boolean started = false;
        for (ASTNode child : children) {
            TextRange childRange = child.getTextRange();
            if (childRange.getStartOffset() == range.getStartOffset()) {
                started = true;
            }
            if (childRange.getEndOffset() >= range.getEndOffset()) {
                return started && childRange.getEndOffset() == range.getEndOffset();
            }
        }
        return false;
    }

    protected final Wrap createWrapForChildren(boolean wrapFirstElement) {
        WrapType wrapType = MarkdownBlocks.shouldWrapText(myNode, myValues) ? WrapType.NORMAL : WrapType.NONE;
        return Wrap.createWrap(wrapType, wrapFirstElement);
    }

    protected final void processTextElement(List<Block> result, ASTNode node, Wrap wrap, boolean wrapFirstElement) {
        CharSequence text = node.getChars();
        int shift = node.getStartOffset();
        Wrap noneWrap = Wrap.createWrap(WrapType.NONE, false);
        boolean isFirst = true;
        for (TextRange range : MarkdownTextUtil.splitTextForWrapping(text)) {
            CharSequence word = range.subSequence(text);
            // A word of nothing but punctuation is surrounded by elements which are no text, by whitespaces, or it is at the start
            // or at the end of the text. In all of those cases the punctuation shouldn't be wrapped at all.
            boolean isWrapped = !MarkdownTextUtil.isPunctuation(word)
                && !MarkdownTextUtil.isOrderedListMarker(word)
                && !(range.getEndOffset() == text.length() && isOrderedListMarkerWithNextNode(node, word))
                && (!isFirst || wrapFirstElement);
            result.add(new MarkdownRangedFormattingBlock(
                node, range.shiftRight(shift), myValues, mySpacing, myContentAlignment, isWrapped ? wrap : noneWrap
            ));
            isFirst = false;
        }
    }

    /**
     * The parenthesis of a marker such as {@code 1)} is a token of its own.
     */
    private static boolean isOrderedListMarkerWithNextNode(ASTNode node, CharSequence word) {
        ASTNode next = node.getTreeNext();
        return next != null
            && next.getElementType() == MarkdownTokenTypes.RPAREN
            && MarkdownTextUtil.isOrderedListMarker(word + ")");
    }
}
