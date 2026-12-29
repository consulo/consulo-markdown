package org.intellij.plugins.markdown.lang.psi.impl;

import consulo.annotation.access.RequiredReadAction;
import consulo.document.util.TextRange;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.localize.LocalizeValue;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import jakarta.annotation.Nonnull;

import java.util.ArrayList;
import java.util.List;

public class MarkdownTableRowImpl extends MarkdownCompositePsiElementBase {
    public MarkdownTableRowImpl(@Nonnull ASTNode node) {
        super(node);
    }

    /**
     * The spaces around the text of a cell belong to the cell. There is no element for a cell without any character, it has an empty range
     * between two pipes.
     *
     * @param columnCount how many columns the table has, what follows them is not a cell
     * @return less ranges than columns if the row is a short one
     */
    @RequiredReadAction
    public List<TextRange> getCellRanges(int columnCount) {
        List<TextRange> ranges = new ArrayList<>();
        boolean afterPipe = false;
        for (ASTNode child = getNode().getFirstChildNode(); child != null && ranges.size() < columnCount; child = child.getTreeNext()) {
            IElementType type = child.getElementType();
            if (type == MarkdownElementTypes.TABLE_CELL) {
                ranges.add(child.getTextRange());
                afterPipe = false;
            }
            else if (type == MarkdownTokenTypes.TABLE_SEPARATOR) {
                if (afterPipe) {
                    ranges.add(TextRange.from(child.getStartOffset(), 0));
                }
                afterPipe = true;
            }
        }
        return ranges;
    }

    @Override
    @RequiredReadAction
    public LocalizeValue getPresentableTagName() {
        return getNode().getElementType() == MarkdownElementTypes.TABLE_HEADER
            ? LocalizeValue.localizeTODO("th")
            : LocalizeValue.localizeTODO("tr");
    }
}
