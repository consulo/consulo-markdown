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

import org.jspecify.annotations.Nullable;

/**
 * What stands after the number of an item of an ordered list.
 */
public enum OrderedListMarker {
    KEEP(null),
    PARENTHESIS(')'),
    DOT('.');

    private final @Nullable Character myDelimiter;

    OrderedListMarker(@Nullable Character delimiter) {
        myDelimiter = delimiter;
    }

    /**
     * @return {@code null} if the delimiter stays as it is
     */
    public @Nullable Character getDelimiter() {
        return myDelimiter;
    }
}
