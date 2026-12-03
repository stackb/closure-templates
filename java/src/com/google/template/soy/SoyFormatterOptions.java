/*
 * Copyright 2025 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.template.soy;

import com.google.auto.value.AutoValue;

/** Options for formatting Soy files. */
@AutoValue
public abstract class SoyFormatterOptions {

  /** The default indent size (2 spaces). */
  public static final int DEFAULT_INDENT_SIZE = 2;

  /** The default maximum line width (100 characters). */
  public static final int DEFAULT_MAX_LINE_WIDTH = 100;

  /** Returns the number of spaces to use for each indentation level. */
  public abstract int indentSize();

  /** Returns the maximum line width before wrapping. */
  public abstract int maxLineWidth();

  /** Returns whether to preserve empty lines in the output. */
  public abstract boolean preserveEmptyLines();

  /** Returns whether to sort imports alphabetically. */
  public abstract boolean sortImports();

  public static Builder builder() {
    return new AutoValue_SoyFormatterOptions.Builder()
        .setIndentSize(DEFAULT_INDENT_SIZE)
        .setMaxLineWidth(DEFAULT_MAX_LINE_WIDTH)
        .setPreserveEmptyLines(true)
        .setSortImports(false);
  }

  public static SoyFormatterOptions defaults() {
    return builder().build();
  }

  /** Builder for {@link SoyFormatterOptions}. */
  @AutoValue.Builder
  public abstract static class Builder {

    public abstract Builder setIndentSize(int indentSize);

    public abstract Builder setMaxLineWidth(int maxLineWidth);

    public abstract Builder setPreserveEmptyLines(boolean preserveEmptyLines);

    public abstract Builder setSortImports(boolean sortImports);

    public abstract SoyFormatterOptions build();
  }
}
