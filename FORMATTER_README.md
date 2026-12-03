# Soy Template Formatter

A code formatter for Closure Templates (.soy files) that provides consistent formatting with configurable options.

## Features

- **Consistent indentation** - Configurable indent size (default: 2 spaces)
- **Automatic code formatting** - Formats templates, control structures, print statements, and more
- **In-place editing** - Format files directly or output to stdout
- **Check mode** - Verify files are formatted without making changes
- **Configurable options** - Customize indent size, line width, and more

## Usage

### Command Line

#### Format and print to stdout
```bash
java -jar SoyFormatterMain.jar template.soy
```

#### Format file in place
```bash
java -jar SoyFormatterMain.jar --inPlace template.soy
```

#### Format multiple files
```bash
java -jar SoyFormatterMain.jar --inPlace *.soy
```

#### Check if files are formatted
```bash
java -jar SoyFormatterMain.jar --check *.soy
```

#### Custom indent size
```bash
java -jar SoyFormatterMain.jar --indentSize 4 --inPlace template.soy
```

### Options

- `--indentSize <n>` - Number of spaces per indentation level (default: 2)
- `--maxLineWidth <n>` - Maximum line width before wrapping (default: 100)
- `--preserveEmptyLines` - Preserve empty lines in the output (default: true)
- `--sortImports` - Sort import statements alphabetically (default: false)
- `--inPlace, -i` - Format files in place (overwrite original files)
- `--check` - Check if files are formatted without making changes
- `--help, -h` - Show help message

### Programmatic API

```java
import com.google.template.soy.SoyFormatter;
import com.google.template.soy.SoyFormatterOptions;
import com.google.template.soy.SoyFileSet;

// Create formatter with options
SoyFormatterOptions options = SoyFormatterOptions.builder()
    .setIndentSize(2)
    .setMaxLineWidth(100)
    .build();

SoyFormatter formatter = new SoyFormatter(options);

// Parse Soy file
SoyFileSet fileSet = SoyFileSet.builder()
    .add(soyContent, "template.soy")
    .build();

SoyFileSetNode fileSetNode = fileSet.parse().fileSet();

// Format
String formatted = formatter.format(fileSetNode);
```

## What Gets Formatted

The formatter handles:

- **Templates** - Basic, delegate, and element templates
- **Control structures** - `{if}`, `{for}`, `{switch}`, etc.
- **Print statements** - `{$variable}`, `{expression}`, etc.
- **Let statements** - Both value and content variants
- **Call statements** - Template calls with parameters
- **Messages** - `{msg}` blocks with descriptions
- **Imports** - Import statements
- **Raw text** - HTML and text content
- **Comments** - Template documentation

## Examples

### Before Formatting

```soy
{namespace myapp.templates}

{template hello}
{@param name:string}
{@param age:int}
{if $age > 18}
Hello, adult {$name}!
{else}
Hello, {$name}!
{/if}
{/template}
```

### After Formatting

```soy
{namespace myapp.templates}

{template hello}
  {@param name: string}
  {@param age: int}
  {if $age > 18}
    Hello, adult {$name}!
  {else}
    Hello, {$name}!
  {/if}
{/template}
```

## Building

To build the formatter from source:

```bash
# Using Maven
mvn clean package

# Using Bazel (if configured)
bazel build //java/src/com/google/template/soy:SoyFormatterMain
```

## Testing

Run the test suite:

```bash
# Using Maven
mvn test -Dtest=SoyFormatterTest

# Using Bazel (if configured)
bazel test //java/tests/com/google/template/soy:SoyFormatterTest
```

## Integration with IDEs and Build Tools

### Pre-commit Hook

Add to `.git/hooks/pre-commit`:

```bash
#!/bin/bash
# Format Soy files before commit
changed_soy_files=$(git diff --cached --name-only --diff-filter=ACM | grep '\.soy$')
if [ -n "$changed_soy_files" ]; then
    java -jar SoyFormatterMain.jar --inPlace $changed_soy_files
    git add $changed_soy_files
fi
```

### CI/CD Integration

```bash
# Check if files are formatted in CI
java -jar SoyFormatterMain.jar --check src/**/*.soy
if [ $? -ne 0 ]; then
    echo "Error: Some Soy files are not formatted. Run formatter with --inPlace."
    exit 1
fi
```

## Architecture

The formatter consists of three main components:

1. **SoyFormatterOptions** - Configuration options for formatting behavior
2. **SoyFormatter** - Visitor that traverses the Soy AST and generates formatted output
3. **SoyFormatterMain** - Command-line interface for the formatter

The formatter uses the existing Soy parser to build an Abstract Syntax Tree (AST), then traverses it using the visitor pattern to generate consistently formatted source code.

## Limitations

- Currently uses `toSourceString()` fallback for some node types
- Line wrapping is not yet fully implemented
- Some edge cases may need refinement

## Contributing

Contributions are welcome! Please:

1. Add tests for new functionality
2. Follow the existing code style
3. Update this README with any new features or options

## License

Apache License 2.0 - See LICENSE file for details
