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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.google.common.io.Files;
import java.io.File;
import java.nio.charset.StandardCharsets;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

/**
 * Unit tests for {@link SoyFormatterMain}.
 */
@RunWith(JUnit4.class)
public class SoyFormatterMainTest {

  @Rule
  public TemporaryFolder tempFolder = new TemporaryFolder();

  private SoyFormatterMain formatterMain;

  @Before
  public void setUp() {
    formatterMain = new SoyFormatterMain();
  }

  @Test
  public void testFormatSoyFile_simpleTemplate() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template hello}\n"
        + "  {@param name: string}\n"
        + "  Hello {$name}!\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    assertTrue(result.contains("{namespace test}"));
    assertTrue(result.contains("{template hello}"));
    assertTrue(result.contains("Hello {$name}!"));
  }

  @Test
  public void testFormatSoyFile_withIfStatement() {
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

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    assertTrue(result.contains("{if $value > 0}"));
    assertTrue(result.contains("Positive"));
    assertTrue(result.contains("Not positive"));
  }

  @Test
  public void testFormatSoyFile_customIndent() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template foo}\n"
        + "  {@param x: int}\n"
        + "  Value: {$x}\n"
        + "{/template}\n";

    SoyFormatterOptions options = SoyFormatterOptions.builder()
        .setIndentSize(4)
        .build();

    SoyFormatter formatter = new SoyFormatter(options);
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    // With 4-space indent, parameters should be indented by 4
    assertTrue(result.contains("    {@param x: int}"));
  }

  @Test
  public void testFormatSoyFile_invalidSyntax() {
    String input = "{namespace test}\n{template broken";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());

    try {
      formatterMain.formatSoyFile("test.soy", input, formatter);
      fail("Expected RuntimeException for invalid syntax");
    } catch (RuntimeException e) {
      assertTrue(e.getMessage().contains("Parse errors"));
    }
  }

  @Test
  public void testFormatSoyFile_multipleTemplates() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template first}\n"
        + "  First template\n"
        + "{/template}\n"
        + "{template second}\n"
        + "  {@param value: string}\n"
        + "  Second: {$value}\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    assertTrue(result.contains("{template first}"));
    assertTrue(result.contains("{template second}"));
    assertTrue(result.contains("First template"));
    assertTrue(result.contains("Second: {$value}"));
  }

  @Test
  public void testFormatSoyFile_preservesNamespace() {
    String input =
        "{namespace my.app.templates}\n"
        + "\n"
        + "{template hello}\n"
        + "  Hello!\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertTrue(result.contains("{namespace my.app.templates}"));
  }

  @Test
  public void testFormatSoyFile_htmlContent() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template page}\n"
        + "  <div>\n"
        + "    <h1>Title</h1>\n"
        + "  </div>\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    // HTML content should be preserved (though format may differ)
    assertTrue(result.contains("div"));
    assertTrue(result.contains("Title"));
  }

  @Test
  public void testFormatSoyFile_withLetStatement() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template example}\n"
        + "  {@param value: int}\n"
        + "  {let $double: $value * 2 /}\n"
        + "  Result: {$double}\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    // Let statement should be present (format may vary)
    assertTrue(result.contains("$double"));
    assertTrue(result.contains("Result"));
  }

  @Test
  public void testFormatSoyFile_emptyTemplate() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template empty}\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    assertTrue(result.contains("{template empty}"));
    assertTrue(result.contains("{/template}"));
  }

  @Test
  public void testFormatSoyFile_withParameters() {
    String input =
        "{namespace test}\n"
        + "\n"
        + "{template greet}\n"
        + "  {@param name: string}\n"
        + "  {@param age: int}\n"
        + "  {@param? email: string}\n"
        + "  Hello {$name}, age {$age}\n"
        + "{/template}\n";

    SoyFormatter formatter = new SoyFormatter(SoyFormatterOptions.defaults());
    String result = formatterMain.formatSoyFile("test.soy", input, formatter);

    assertNotNull(result);
    // Parameters should be present (format may vary slightly)
    assertTrue(result.contains("@param name"));
    assertTrue(result.contains("@param age"));
    assertTrue(result.contains("@param"));  // Both required and optional params
    assertTrue(result.contains("email"));
  }
}
