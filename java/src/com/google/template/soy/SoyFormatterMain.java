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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.io.Files;
import com.google.template.soy.base.SourceFilePath;
import com.google.template.soy.base.SourceLogicalPath;
import com.google.template.soy.base.internal.SoyFileSupplier;
import com.google.template.soy.conformance.ValidatedConformanceConfig;
import com.google.template.soy.css.CssRegistry;
import com.google.template.soy.error.ErrorReporter;
import com.google.template.soy.passes.PassManager;
import com.google.template.soy.passes.PluginResolver;
import com.google.template.soy.plugin.java.ReflectiveMethodChecker;
import com.google.template.soy.shared.SoyGeneralOptions;
import com.google.template.soy.shared.ToggleRegistry;
import com.google.template.soy.shared.internal.InternalPlugins;
import com.google.template.soy.shared.internal.SoySimpleScope;
import com.google.template.soy.soytree.SoyFileSetNode;
import com.google.template.soy.types.SoyTypeRegistry;
import com.google.template.soy.types.SoyTypeRegistryBuilder;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.kohsuke.args4j.Argument;
import org.kohsuke.args4j.CmdLineException;
import org.kohsuke.args4j.CmdLineParser;
import org.kohsuke.args4j.Option;

/**
 * Main class for the Soy formatter. Formats Soy template files with consistent indentation
 * and style.
 *
 * <p>Usage:
 * <pre>
 *   java -jar SoyFormatterMain.jar [options] file1.soy file2.soy ...
 * </pre>
 */
public class SoyFormatterMain {

  @Option(
      name = "--indentSize",
      usage = "Number of spaces per indentation level (default: 2)")
  private int indentSize = SoyFormatterOptions.DEFAULT_INDENT_SIZE;

  @Option(
      name = "--maxLineWidth",
      usage = "Maximum line width before wrapping (default: 100)")
  private int maxLineWidth = SoyFormatterOptions.DEFAULT_MAX_LINE_WIDTH;

  @Option(
      name = "--preserveEmptyLines",
      usage = "Preserve empty lines in the output (default: true)")
  private boolean preserveEmptyLines = true;

  @Option(
      name = "--sortImports",
      usage = "Sort import statements alphabetically (default: false)")
  private boolean sortImports = false;

  @Option(
      name = "--inPlace",
      aliases = {"-i"},
      usage = "Format files in place (overwrite original files)")
  private boolean inPlace = false;

  @Option(
      name = "--check",
      usage = "Check if files are formatted without making changes. Exit with code 1 if any files need formatting.")
  private boolean check = false;

  @Option(
      name = "--help",
      aliases = {"-h"},
      usage = "Show this help message",
      help = true)
  private boolean help = false;

  @Argument(metaVar = "FILES", usage = "Soy files to format")
  private List<String> files = new ArrayList<>();

  public static void main(String[] args) {
    new SoyFormatterMain().run(args);
  }

  private void run(String[] args) {
    CmdLineParser parser = new CmdLineParser(this);

    try {
      parser.parseArgument(args);

      if (help) {
        printUsage(parser);
        System.exit(0);
      }

      if (files.isEmpty()) {
        System.err.println("Error: No input files specified");
        printUsage(parser);
        System.exit(1);
      }

      if (inPlace && check) {
        System.err.println("Error: Cannot use --inPlace and --check together");
        System.exit(1);
      }

      SoyFormatterOptions options = SoyFormatterOptions.builder()
          .setIndentSize(indentSize)
          .setMaxLineWidth(maxLineWidth)
          .setPreserveEmptyLines(preserveEmptyLines)
          .setSortImports(sortImports)
          .build();

      boolean needsFormatting = formatFiles(options);

      if (check && needsFormatting) {
        System.exit(1);
      }

    } catch (CmdLineException e) {
      System.err.println("Error: " + e.getMessage());
      printUsage(parser);
      System.exit(1);
    } catch (Exception e) {
      System.err.println("Error: " + e.getMessage());
      e.printStackTrace();
      System.exit(1);
    }
  }

  /**
   * Formats the specified files and returns true if any files needed formatting.
   * Package-private for testing.
   */
  boolean formatFiles(SoyFormatterOptions options) throws IOException {
    boolean needsFormatting = false;
    SoyFormatter formatter = new SoyFormatter(options);

    for (String filePath : files) {
      File file = new File(filePath);

      if (!file.exists()) {
        System.err.println("Warning: File not found: " + filePath);
        continue;
      }

      if (!file.isFile()) {
        System.err.println("Warning: Not a file: " + filePath);
        continue;
      }

      try {
        String originalContent = Files.asCharSource(file, StandardCharsets.UTF_8).read();
        String formattedContent = formatSoyFile(filePath, originalContent, formatter);

        if (!originalContent.equals(formattedContent)) {
          needsFormatting = true;

          if (check) {
            System.out.println("Would reformat: " + filePath);
          } else if (inPlace) {
            Files.asCharSink(file, StandardCharsets.UTF_8).write(formattedContent);
            System.out.println("Formatted: " + filePath);
          } else {
            System.out.println("=== " + filePath + " ===");
            System.out.println(formattedContent);
          }
        } else if (!check) {
          System.out.println("Already formatted: " + filePath);
        }

      } catch (Exception e) {
        System.err.println("Error formatting " + filePath + ": " + e.getMessage());
        throw e;
      }
    }

    return needsFormatting;
  }

  /**
   * Formats a single Soy file.
   * Package-private for testing.
   */
  String formatSoyFile(String filePath, String content, SoyFormatter formatter) {
    SourceFilePath sourceFilePath = SourceFilePath.create(filePath, filePath);
    SoyFileSupplier supplier = SoyFileSupplier.Factory.create(content, sourceFilePath);
    SourceLogicalPath logicalPath = SourceLogicalPath.create(filePath);

    ErrorReporter errorReporter = ErrorReporter.create();
    SoyTypeRegistry typeRegistry = SoyTypeRegistryBuilder.create();
    SoyGeneralOptions generalOptions = new SoyGeneralOptions();

    // Set up plugin resolver with internal plugins - allow undefined to skip validation
    var scopedData = new SoySimpleScope();
    var soyFunctions = InternalPlugins.internalLegacyFunctions();
    var soyPrintDirectives = InternalPlugins.internalDirectives(scopedData);
    var sourceFunctions = InternalPlugins.internalFunctionDescriptors();
    var soyMethods = InternalPlugins.internalMethods();

    // Use ALLOW_UNDEFINED_AND_WARN mode to skip strict type checking for formatting
    PluginResolver pluginResolver = new PluginResolver(
        PluginResolver.Mode.ALLOW_UNDEFINED_AND_WARN,
        soyPrintDirectives,
        soyFunctions,
        sourceFunctions,
        soyMethods,
        errorReporter);

    PassManager passManager = new PassManager.Builder()
        .setErrorReporter(errorReporter)
        .setGeneralOptions(generalOptions)
        .setTypeRegistry(typeRegistry)
        .setCssRegistry(CssRegistry.EMPTY)
        .setToggleRegistry(ToggleRegistry.EMPTY)
        .setSoyPrintDirectives(soyPrintDirectives)
        .setPluginResolver(pluginResolver)
        .setJavaPluginValidator(new ReflectiveMethodChecker())
        .setConformanceConfig(ValidatedConformanceConfig.EMPTY)
        .desugarHtmlNodes(false)  // Don't desugar HTML for formatting
        .insertEscapingDirectives(false)  // Don't insert escaping directives
        .addHtmlAttributesForDebugging(false)  // No debug attributes
        .addHtmlAttributesForLogging(false)  // No logging attributes
        .optimize(false)  // Don't optimize for formatting
        .allowUnknownGlobals()  // Allow unknown globals for formatting
        .allowUnknownJsGlobals()  // Allow unknown JS globals for formatting
        .build();

    SoyFileSetNode fileSetNode = SoyFileSetParser.newBuilder()
        .setSoyFileSuppliers(ImmutableMap.of(logicalPath, supplier))
        .setCompilationUnits(ImmutableList.of())
        .setTypeRegistry(typeRegistry)
        .setCssRegistry(CssRegistry.EMPTY)
        .setToggleRegistry(ToggleRegistry.EMPTY)
        .setPassManager(passManager)
        .setErrorReporter(errorReporter)
        .build()
        .parse()
        .fileSet();

    // Only fail on syntax errors, not type errors
    // Type errors are warnings when formatting - we just want to preserve the type names
    if (errorReporter.hasErrors()) {
      // Filter out type-related errors and only fail on actual syntax errors
      var errors = errorReporter.getErrors();
      boolean hasSyntaxError = errors.stream()
          .anyMatch(error -> {
            String msg = error.message();
            // Allow type-related errors to pass through - we still want to format
            return !msg.contains("Unknown type")
                && !msg.contains("Unknown import")
                && !msg.contains("not defined")
                && !msg.contains("undefined");
          });

      if (hasSyntaxError) {
        throw new RuntimeException("Parse errors: " + errors);
      }
    }

    return formatter.format(fileSetNode);
  }

  private void printUsage(CmdLineParser parser) {
    System.err.println("Soy Template Formatter");
    System.err.println();
    System.err.println("Usage: java -jar SoyFormatterMain.jar [options] file1.soy file2.soy ...");
    System.err.println();
    System.err.println("Options:");
    parser.printUsage(System.err);
    System.err.println();
    System.err.println("Examples:");
    System.err.println("  # Format a file and print to stdout");
    System.err.println("  java -jar SoyFormatterMain.jar my-template.soy");
    System.err.println();
    System.err.println("  # Format a file in place");
    System.err.println("  java -jar SoyFormatterMain.jar --inPlace my-template.soy");
    System.err.println();
    System.err.println("  # Check if files are formatted");
    System.err.println("  java -jar SoyFormatterMain.jar --check *.soy");
    System.err.println();
    System.err.println("  # Format with custom indent size");
    System.err.println("  java -jar SoyFormatterMain.jar --indentSize 4 --inPlace *.soy");
  }

  /** Package-private constructor for testing. */
  SoyFormatterMain() {}
}
