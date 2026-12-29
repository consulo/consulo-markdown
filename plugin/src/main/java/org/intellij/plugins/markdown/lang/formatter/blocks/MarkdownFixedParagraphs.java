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
package org.intellij.plugins.markdown.lang.formatter.blocks;

import consulo.language.ast.ASTNode;
import org.intellij.markdown.parser.markerblocks.providers.HtmlBlockProvider;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypeSets;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Finds the paragraphs which are another text when their lines are moved. Such a paragraph is one block, so its lines keep their positions
 * to each other.
 *
 * @author VISTALL
 * @since 2026-12-29
 */
public final class MarkdownFixedParagraphs {
    /**
     * The start of a line which begins a list, a header, a quote, a fence, a table or HTML, or makes a header of the line before it.
     */
    private static final Pattern BLOCK_START = Pattern.compile(
        "[ \\t]*+(?:"
            + "(?:[-+*]|\\d{1,9}[.)]|#{1,6})(?:[ \\t]|$)"
            + "|>|```|~~~"
            + "|=+[ \\t]*$|(?=[|:]*-)[-|: \\t]+$|(?:[*][ \\t]*){3,}+$|(?:_[ \\t]*){3,}+$"
            + "|<[?!]|</?(?:script|style|" + HtmlBlockProvider.TAG_NAMES.replace(", ", "|") + ")(?:[ \\t>/]|$)"
            + ")",
        Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PREFORMATTED_TEXT = Pattern.compile("<(?:pre|textarea)[ \\t>]", Pattern.CASE_INSENSITIVE);

    private MarkdownFixedParagraphs() {
    }

    /**
     * A line after the first one can look like the start of another block and still be text, because it is indented by four columns or
     * more. The spaces and the line breaks of preformatted text inside of the paragraph are visible.
     */
    public static boolean isFixed(ASTNode paragraph) {
        CharSequence text = paragraph.getChars();
        if (PREFORMATTED_TEXT.matcher(text).find()) {
            return true;
        }
        int lineEnd = MarkdownTextUtil.getLineEnd(text, 0);
        if (lineEnd == text.length()) {
            return false;
        }
        List<Integer> quoteColumns = getQuoteColumns(paragraph);
        while (lineEnd < text.length()) {
            int lineStart = skipQuoteMarkers(text, lineEnd + 1, quoteColumns);
            lineEnd = MarkdownTextUtil.getLineEnd(text, lineStart);
            if (BLOCK_START.matcher(text.subSequence(lineStart, lineEnd)).lookingAt()) {
                return true;
            }
        }
        return false;
    }

    /**
     * The other lines of the first paragraph of a list item do not move with the marker, unless the whole item is one block.
     */
    static boolean isFixedItem(ASTNode item) {
        for (ASTNode child = item.getFirstChildNode(); child != null; child = child.getTreeNext()) {
            if (child.getElementType() == MarkdownElementTypes.PARAGRAPH) {
                return isFixed(child);
            }
            if (MarkdownTokenTypeSets.LISTS.contains(child.getElementType())) {
                return false;
            }
        }
        return false;
    }

    /**
     * @return the columns of the quotes around the node, the outer one is the first
     */
    private static List<Integer> getQuoteColumns(ASTNode node) {
        List<Integer> result = new ArrayList<>();
        for (ASTNode parent = node.getTreeParent(); parent != null; parent = parent.getTreeParent()) {
            if (parent.getElementType() == MarkdownElementTypes.BLOCK_QUOTE) {
                result.add(0, MarkdownBlocks.getColumn(parent));
            }
        }
        return result;
    }

    private static int skipQuoteMarkers(CharSequence text, int lineStart, List<Integer> quoteColumns) {
        int result = lineStart;
        int lineEnd = MarkdownTextUtil.getLineEnd(text, lineStart);
        for (int quoteColumn : quoteColumns) {
            int offset = MarkdownTextUtil.skipWhitespace(text, result, lineEnd);
            if (offset == lineEnd
                || text.charAt(offset) != '>'
                || MarkdownTextUtil.getColumn(text, lineStart, offset) > quoteColumn + MarkdownTextUtil.MAX_BLOCK_INDENT) {
                break;
            }
            result = offset + 1;
        }
        return result;
    }
}
