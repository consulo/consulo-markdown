package org.intellij.plugins.markdown.lang.psi.impl;

import consulo.annotation.access.RequiredReadAction;
import consulo.language.ast.ASTNode;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import jakarta.annotation.Nonnull;
import org.intellij.plugins.markdown.lang.MarkdownElementTypes;

import java.util.List;

public class MarkdownListImpl extends MarkdownCompositePsiElementBase {
    public MarkdownListImpl(@Nonnull ASTNode node) {
        super(node);
    }

    @RequiredReadAction
    public List<MarkdownListItemImpl> getItems() {
        return PsiTreeUtil.getChildrenOfTypeAsList(this, MarkdownListItemImpl.class);
    }

    @Override
    @RequiredReadAction
    public LocalizeValue getPresentableTagName() {
        return getNode().getElementType() == MarkdownElementTypes.ORDERED_LIST
            ? LocalizeValue.localizeTODO("ol")
            : LocalizeValue.localizeTODO("ul");
    }
}
