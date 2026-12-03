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

import com.google.common.base.Strings;
import com.google.template.soy.soytree.*;
import com.google.template.soy.soytree.SoyNode.ParentSoyNode;
import com.google.template.soy.soytree.defn.TemplateParam;

/**
 * Visitor that formats Soy files by traversing the AST and generating consistently
 * formatted source code.
 */
public class SoyFormatter extends AbstractReturningSoyNodeVisitor<String> {

  private final SoyFormatterOptions options;
  private int indentLevel;
  private final StringBuilder output;

  public SoyFormatter(SoyFormatterOptions options) {
    this.options = options;
    this.indentLevel = 0;
    this.output = new StringBuilder();
  }

  /**
   * Formats a Soy file set and returns the formatted source code.
   */
  public String format(SoyFileSetNode node) {
    output.setLength(0);
    indentLevel = 0;
    return visit(node);
  }

  @Override
  protected String visit(SoyNode node) {
    String result = super.visit(node);
    return result != null ? result : "";
  }

  @Override
  protected String visitSoyFileSetNode(SoyFileSetNode node) {
    StringBuilder result = new StringBuilder();
    for (SoyFileNode fileNode : node.getChildren()) {
      result.append(visit(fileNode));
    }
    return result.toString();
  }

  @Override
  protected String visitSoyFileNode(SoyFileNode node) {
    StringBuilder result = new StringBuilder();

    // Add namespace declaration
    if (node.getNamespace() != null) {
      result.append("{namespace ").append(node.getNamespace()).append("}\n\n");
    }

    // Add imports
    for (ImportNode importNode : node.getImports()) {
      result.append(visit(importNode));
    }

    if (!node.getImports().isEmpty()) {
      result.append("\n");
    }

    // Add templates and other top-level nodes
    boolean firstTemplate = true;
    for (SoyNode child : node.getChildren()) {
      if (!(child instanceof ImportNode)) {
        // Add blank line between templates for readability
        if (!firstTemplate && child instanceof TemplateNode) {
          result.append("\n");
        }
        result.append(visit(child));
        if (child instanceof TemplateNode) {
          firstTemplate = false;
        }
      }
    }

    return result.toString();
  }

  @Override
  protected String visitImportNode(ImportNode node) {
    // Format import statement manually to preserve spacing
    StringBuilder result = new StringBuilder("import ");

    // Get the identifiers list
    var identifiers = node.getIdentifiers();
    if (!identifiers.isEmpty()) {
      result.append("{");
      for (int i = 0; i < identifiers.size(); i++) {
        if (i > 0) {
          result.append(", ");  // Add space after comma
        }
        result.append(identifiers.get(i).name());
      }
      result.append("}");
    }

    // Add the path
    result.append(" from '").append(node.getPath()).append("'");

    return result.toString() + "\n";
  }

  @Override
  protected String visitTemplateBasicNode(TemplateBasicNode node) {
    return formatTemplate(node);
  }

  @Override
  protected String visitTemplateElementNode(TemplateElementNode node) {
    return formatTemplate(node);
  }

  @Override
  protected String visitTemplateDelegateNode(TemplateDelegateNode node) {
    return formatTemplate(node);
  }

  private String formatTemplate(TemplateNode node) {
    StringBuilder result = new StringBuilder();

    // Add template javadoc comment if present
    if (node.getSoyDocDesc() != null && !node.getSoyDocDesc().isEmpty()) {
      result.append(indent()).append("/**\n");
      result.append(indent()).append(" * ").append(node.getSoyDocDesc()).append("\n");
      result.append(indent()).append(" */\n");
    }

    // Add template opening tag
    result.append(indent()).append("{template ");
    result.append(node.getPartialTemplateName());

    // Add template attributes (kind, visibility, etc.) if not default
    if (node.getContentKind() != null
        && !node.getContentKind().toString().equals("HTML")) {
      result.append(" kind=\"").append(node.getContentKind()).append("\"");
    }

    if (node instanceof TemplateBasicNode) {
      TemplateBasicNode basicNode = (TemplateBasicNode) node;
      if (basicNode.getVisibility() != null
          && !basicNode.getVisibility().toString().equals("PUBLIC")) {
        result.append(" visibility=\"").append(basicNode.getVisibility()).append("\"");
      }
    }

    result.append("}\n");

    // Add parameters
    for (TemplateParam param : node.getParams()) {
      result.append(indent(1)).append("{@param");
      if (param.isRequired()) {
        result.append(" ");
      } else {
        result.append("? ");
      }
      result.append(param.name()).append(": ");
      // Use TypeNode to preserve original type name instead of resolved type
      if (param.getTypeNode() != null) {
        result.append(param.getTypeNode().toString());
      } else {
        result.append(param.type());
      }
      result.append("}");
      if (param.desc() != null && !param.desc().isEmpty()) {
        result.append("  /** ").append(param.desc()).append(" */");
      }
      result.append("\n");
    }

    // Add template body
    indentLevel++;
    // Track if we need indentation for the next line
    boolean needsIndent = true;
    for (SoyNode child : node.getChildren()) {
      String childOutput = visit(child);
      if (needsIndent && !childOutput.isEmpty()) {
        result.append(indent());
        needsIndent = false;
      }
      result.append(childOutput);
      // Check if child output ends with newline
      if (childOutput.endsWith("\n")) {
        needsIndent = true;
      }
    }
    // Ensure we end with a newline before the closing tag
    if (!needsIndent && result.length() > 0) {
      result.append("\n");
    }
    indentLevel--;

    // Add template closing tag
    result.append(indent()).append("{/template}\n");

    return result.toString();
  }

  @Override
  protected String visitRawTextNode(RawTextNode node) {
    String text = node.getRawText();
    // Don't skip empty text, it might be significant for spacing
    return text;
  }

  @Override
  protected String visitPrintNode(PrintNode node) {
    StringBuilder result = new StringBuilder();
    result.append("{");
    result.append(node.getExpr().toSourceString());

    // Add print directives
    for (PrintDirectiveNode directive : node.getChildren()) {
      result.append(" |").append(directive.getName());
    }

    result.append("}");
    return result.toString();
  }

  @Override
  protected String visitIfNode(IfNode node) {
    StringBuilder result = new StringBuilder();
    boolean isFirst = true;

    for (SoyNode child : node.getChildren()) {
      if (child instanceof IfCondNode) {
        IfCondNode condNode = (IfCondNode) child;
        // Don't add indent for {if because parent already did it
        // But do add indent for {elseif to align with {if
        if (condNode.getCommandName().equals("if")) {
          result.append("{if ");
        } else {
          result.append("{elseif ");
        }
        result.append(condNode.getExpr().toSourceString()).append("}\n");

        indentLevel++;
        boolean needsIndent = true;
        for (SoyNode bodyChild : condNode.getChildren()) {
          String childOutput = visit(bodyChild);
          if (needsIndent && !childOutput.isEmpty() && !childOutput.startsWith("\n")) {
            result.append(indent());
            needsIndent = false;
          }
          result.append(childOutput);
          if (childOutput.endsWith("\n")) {
            needsIndent = true;
          }
        }
        if (!needsIndent) {
          result.append("\n");
        }
        indentLevel--;
      } else if (child instanceof IfElseNode) {
        result.append("{else}\n");

        indentLevel++;
        boolean needsIndent = true;
        for (SoyNode bodyChild : ((IfElseNode) child).getChildren()) {
          String childOutput = visit(bodyChild);
          if (needsIndent && !childOutput.isEmpty() && !childOutput.startsWith("\n")) {
            result.append(indent());
            needsIndent = false;
          }
          result.append(childOutput);
          if (childOutput.endsWith("\n")) {
            needsIndent = true;
          }
        }
        if (!needsIndent) {
          result.append("\n");
        }
        indentLevel--;
      }
      isFirst = false;
    }

    result.append("{/if}\n");
    return result.toString();
  }

  @Override
  protected String visitForNode(ForNode node) {
    StringBuilder result = new StringBuilder();
    result.append(indent()).append("{for ");
    result.append(node.toSourceString().replace("{for ", "").replace("}", ""));
    result.append("}\n");

    indentLevel++;
    visitChildren(node);
    indentLevel--;

    result.append(indent()).append("{/for}\n");
    return result.toString();
  }

  @Override
  protected String visitCallBasicNode(CallBasicNode node) {
    return formatCallNode(node);
  }

  @Override
  protected String visitCallDelegateNode(CallDelegateNode node) {
    return formatCallNode(node);
  }

  private String formatCallNode(CallNode node) {
    StringBuilder result = new StringBuilder();
    result.append(indent()).append("{call ");
    result.append(node.toSourceString().replace("{call ", "").replace(" /}", "").split("}")[0]);

    if (!node.getChildren().isEmpty()) {
      result.append("}\n");
      indentLevel++;
      visitChildren(node);
      indentLevel--;
      result.append(indent()).append("{/call}\n");
    } else {
      result.append(" /}\n");
    }

    return result.toString();
  }

  @Override
  protected String visitMsgNode(MsgNode node) {
    StringBuilder result = new StringBuilder();
    result.append(indent()).append("{msg");

    if (node.getMeaning() != null) {
      result.append(" meaning=\"").append(node.getMeaning()).append("\"");
    }
    if (node.getDesc() != null) {
      result.append(" desc=\"").append(node.getDesc()).append("\"");
    }

    result.append("}\n");

    indentLevel++;
    visitChildren(node);
    indentLevel--;

    result.append(indent()).append("{/msg}\n");
    return result.toString();
  }

  @Override
  protected String visitLetValueNode(LetValueNode node) {
    StringBuilder result = new StringBuilder();
    result.append(indent()).append("{let ").append(node.getVarName());
    result.append(": ").append(node.getExpr().toSourceString());
    result.append(" /}\n");
    return result.toString();
  }

  @Override
  protected String visitLetContentNode(LetContentNode node) {
    StringBuilder result = new StringBuilder();
    result.append(indent()).append("{let ").append(node.getVarName());

    if (node.getContentKind() != null) {
      result.append(" kind=\"").append(node.getContentKind()).append("\"");
    }

    result.append("}\n");

    indentLevel++;
    visitChildren(node);
    indentLevel--;

    result.append(indent()).append("{/let}\n");
    return result.toString();
  }

  @Override
  protected String visitSoyNode(SoyNode node) {
    // Fallback: try to use toSourceString() if available
    try {
      return indent() + node.toSourceString() + "\n";
    } catch (UnsupportedOperationException e) {
      // Some nodes don't support toSourceString()
      if (node instanceof ParentSoyNode) {
        visitChildren((ParentSoyNode<?>) node);
      }
      return "";
    }
  }

  /**
   * Returns the indentation string for the current indent level.
   */
  private String indent() {
    return indent(0);
  }

  /**
   * Returns the indentation string for the current indent level plus an additional offset.
   */
  private String indent(int offset) {
    int totalIndent = (indentLevel + offset) * options.indentSize();
    return Strings.repeat(" ", totalIndent);
  }
}
