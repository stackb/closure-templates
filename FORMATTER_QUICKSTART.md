# Soy Formatter Quick Start

## Building with Bazel

### Build the formatter binary
```bash
bazel build //java/src/com/google/template/soy:SoyFormatterMain
```

### Run the formatter
```bash
# Format a file and print to stdout
bazel run //java/src/com/google/template/soy:SoyFormatterMain -- path/to/template.soy

# Format a file in place
bazel run //java/src/com/google/template/soy:SoyFormatterMain -- --inPlace path/to/template.soy

# Check if files are formatted
bazel run //java/src/com/google/template/soy:SoyFormatterMain -- --check path/to/*.soy
```

### Run the tests
```bash
bazel test //java/tests/com/google/template/soy:SoyFormatterTest
```

## Example Usage

Given a Soy file `example.soy`:

```soy
{namespace myapp}

{template greeting}
{@param name:string}
{@param age:int}
{if $age>=18}
Hello, {$name}! You are an adult.
{else}
Hello, {$name}!
{/if}
{/template}
```

Run the formatter:

```bash
bazel run //java/src/com/google/template/soy:SoyFormatterMain -- --inPlace example.soy
```

Result:

```soy
{namespace myapp}

{template greeting}
  {@param name: string}
  {@param age: int}
  {if $age >= 18}
    Hello, {$name}! You are an adult.
  {else}
    Hello, {$name}!
  {/if}
{/template}
```

## Creating a Standalone JAR (Optional)

If you want to create a standalone JAR that you can run without Bazel:

```bash
# Build the deploy jar
bazel build //java/src/com/google/template/soy:SoyFormatterMain_deploy.jar

# Copy it to a convenient location
cp bazel-bin/java/src/com/google/template/soy/SoyFormatterMain_deploy.jar ~/bin/soy-formatter.jar

# Run it
java -jar ~/bin/soy-formatter.jar --inPlace example.soy
```

## Common Options

- `--indentSize N` - Set indent size (default: 2)
- `--maxLineWidth N` - Set max line width (default: 100)
- `--inPlace` or `-i` - Format files in place
- `--check` - Check if files are formatted (for CI/CD)
- `--sortImports` - Sort imports alphabetically
- `--help` or `-h` - Show help

## CI/CD Integration

### Pre-commit hook

Create `.git/hooks/pre-commit`:

```bash
#!/bin/bash
# Format Soy files before commit
changed_soy_files=$(git diff --cached --name-only --diff-filter=ACM | grep '\.soy$')
if [ -n "$changed_soy_files" ]; then
    bazel run //java/src/com/google/template/soy:SoyFormatterMain -- --inPlace $changed_soy_files
    git add $changed_soy_files
fi
```

Make it executable:

```bash
chmod +x .git/hooks/pre-commit
```

### CI Check

In your CI pipeline:

```bash
# Check if all Soy files are formatted
bazel run //java/src/com/google/template/soy:SoyFormatterMain -- --check $(find . -name "*.soy")

# Or if you have a specific directory
bazel run //java/src/com/google/template/soy:SoyFormatterMain -- --check src/**/*.soy
```

## Build Targets Summary

- **`//java/src/com/google/template/soy:soy_formatter_lib`** - Core formatter library
- **`//java/src/com/google/template/soy:soy_formatter`** - Formatter with CLI
- **`//java/src/com/google/template/soy:SoyFormatterMain`** - Executable binary
- **`//java/tests/com/google/template/soy:SoyFormatterTest`** - Unit tests
