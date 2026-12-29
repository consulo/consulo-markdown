package org.intellij.plugins.markdown.lang.psi.impl;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.ast.ASTNode;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import jakarta.annotation.Nonnull;
import org.intellij.plugins.markdown.lang.MarkdownTokenTypes;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class MarkdownTableImpl extends MarkdownCompositePsiElementBase {
    public MarkdownTableImpl(@Nonnull ASTNode node) {
        super(node);
    }

    /**
     * @return the header and the rows below the separator row
     */
    @RequiredReadAction
    public List<MarkdownTableRowImpl> getRows() {
        return PsiTreeUtil.getChildrenOfTypeAsList(this, MarkdownTableRowImpl.class);
    }

    /**
     * @return the line between the header and the other rows. In a list and in a quote it starts with the prefix of the line
     */
    @RequiredReadAction
    public @Nullable PsiElement getSeparatorRow() {
        return findChildByType(MarkdownTokenTypes.TABLE_SEPARATOR);
    }

    @Override
    public LocalizeValue getPresentableTagName() {
        return LocalizeValue.localizeTODO("table");
    }
}
