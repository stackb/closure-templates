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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import com.google.template.soy.soytree.SoyFileSetNode;
import com.google.template.soy.testing.SoyFileSetParserBuilder;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

/**
 * Unit tests for {@link SoyFormatter}.
 */
@RunWith(JUnit4.class)
public class SoyFormatterTest {

  @Test
  public void testSimpleTemplate() {
    String input =
        "{namespace test}\n"
            + "\n"
            + "{template hello}\n"
            + "  {@param name: string}\n"
            + "  Hello {$name}!\n"
            + "{/template}\n";

    String expected =
        "{namespace test}\n"
            + "\n"
            + "{template hello}\n"
            + "  {@param name: string}\n"
            + "  Hello {$name}!\n"
            + "{/template}\n";

    String formatted = formatSoy(input);
    assertEquals(expected, formatted);
  }

  @Test
  public void testTemplateWithIfStatement() {
    String input =
        "{namespace test}\n"
            + "\n"
            + "{template example}\n"
            + "  {@param value: int}\n"
            + "  {if $value > 0}\n"
            + "    Positive\n"
            + "  {else}\n"
            + "    Not positive\n"
            + "  {/if}\n"
            + "{/template}\n";

    String formatted = formatSoy(input);
    assertNotNull(formatted);
  }

  @Test
  public void testTemplateWithCustomIndent() {
    String input =
        "{namespace test}\n"
            + "\n"
            + "{template hello}\n"
            + "  {@param name: string}\n"
            + "  Hello {$name}!\n"
            + "{/template}\n";

    SoyFormatterOptions options =
        SoyFormatterOptions.builder().setIndentSize(4).build();

    String formatted = formatSoy(input, options);
    assertNotNull(formatted);
  }

  private String formatSoy(String input) {
    return formatSoy(input, SoyFormatterOptions.defaults());
  }

  private String formatSoy(String input, SoyFormatterOptions options) {
    SoyFileSetNode fileSetNode = SoyFileSetParserBuilder
        .forFileContents(input)
        .parse()
        .fileSet();

    SoyFormatter formatter = new SoyFormatter(options);
    return formatter.format(fileSetNode);
  }
}
