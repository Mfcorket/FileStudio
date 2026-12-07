package com.filestudio.convert.impl;

import com.filestudio.convert.ConversionException;
import com.filestudio.convert.FormatConverter;
import com.filestudio.convert.NodeValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * YAML 子集转换器（与 JSONConverter 可产出结构对齐）。
 *
 * <p>仅支持本工程能产出的 YAML 子集：
 * <ul>
 *   <li>对象：key: value 嵌套缩进</li>
 *   <li>数组：- item 列表项</li>
 *   <li>标量：字符串、数字、true/false、null</li>
 *   <li>字符串不加引号时不含特殊字符（换行、冒号、#、-、[]{}）</li>
 * </ul>
 *
 * <p>不支持：锚点、多文档、复杂键、流式集合、块字符串。
 */
public final class YamlConverter implements FormatConverter {

    private static final Pattern KEY_VALUE = Pattern.compile("^\\s*([^:#]+?):\\s*(.*)$");
    private static final Pattern ARRAY_ITEM = Pattern.compile("^\\s*-\\s+(.*)$");
    private static final int MAX_LINE_LENGTH = 1_000_000;
    private static final int MAX_DEPTH = 32;

    public YamlConverter() {}

    @Override
    public String formatId() {
        return "yaml";
    }

    @Override
    public NodeValue read(String content) {
        if (content == null || content.isBlank()) {
            return new NodeValue.ObjectValue(new LinkedHashMap<>());
        }
        String[] lines = content.split("\\r?\\n");
        Parser p = new Parser(lines);
        NodeValue root = p.parseBlock(0);
        return root;
    }

    @Override
    public String write(NodeValue root) {
        StringBuilder sb = new StringBuilder();
        writeNode(sb, root, 0);
        return sb.toString();
    }

    private static void writeNode(StringBuilder sb, NodeValue v, int indent) {
        String pad = "  ".repeat(indent);
        switch (v) {
            case NodeValue.ObjectValue obj -> {
                for (var e : obj.members().entrySet()) {
                    sb.append(pad).append(e.getKey()).append(": ");
                    NodeValue val = e.getValue();
                    if (isScalar(val)) {
                        sb.append(scalarToString(val)).append('\n');
                    } else {
                        sb.append('\n');
                        writeNode(sb, val, indent + 1);
                    }
                }
            }
            case NodeValue.ArrayValue arr -> {
                for (NodeValue item : arr.items()) {
                    sb.append(pad).append("- ");
                    if (isScalar(item)) {
                        sb.append(scalarToString(item)).append('\n');
                    } else {
                        sb.append('\n');
                        writeNode(sb, item, indent + 1);
                    }
                }
            }
            case NodeValue.NullValue n -> sb.append(pad).append("null\n");
            case NodeValue.BoolValue b -> sb.append(pad).append(b.value() ? "true" : "false").append('\n');
            case NodeValue.NumberValue n -> sb.append(pad).append(n.raw()).append('\n');
            case NodeValue.StringValue s -> sb.append(pad).append(escapeScalar(s.value())).append('\n');
        }
    }

    private static boolean isScalar(NodeValue v) {
        return !(v instanceof NodeValue.ObjectValue) && !(v instanceof NodeValue.ArrayValue);
    }

    private static String scalarToString(NodeValue v) {
        return switch (v) {
            case NodeValue.StringValue s -> escapeScalar(s.value());
            case NodeValue.NumberValue n -> n.raw();
            case NodeValue.BoolValue b -> Boolean.toString(b.value());
            case NodeValue.NullValue n -> "null";
            default -> v.toString();
        };
    }

    private static String escapeScalar(String s) {
        if (s.isEmpty() || s.matches(".*[\\n\\r\\t#\\-\\[\\]{}:].*")) {
            return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
        }
        return s;
    }

    private static final class Parser {
        private final String[] lines;
        private int pos = 0;

        Parser(String[] lines) {
            this.lines = lines;
        }

        NodeValue parseBlock(int depth) {
            if (depth > MAX_DEPTH) {
                throw new ConversionException("嵌套深度超过上限 " + MAX_DEPTH);
            }
            // 先判断当前块类型：对象还是数组
            if (pos >= lines.length) {
                return new NodeValue.ObjectValue(new LinkedHashMap<>());
            }
            String line = lines[pos];
            if (line.length() > MAX_LINE_LENGTH) {
                throw new ConversionException("行超过最大长度 " + MAX_LINE_LENGTH);
            }
            String trimmed = line.strip();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                pos++;
                return parseBlock(depth);
            }
            // 数组：以 - 开头
            if (ARRAY_ITEM.matcher(trimmed).matches()) {
                List<NodeValue> items = new ArrayList<>();
                while (pos < lines.length) {
                    String cur = lines[pos];
                    String t = cur.strip();
                    if (t.isEmpty() || t.startsWith("#")) {
                        pos++;
                        continue;
                    }
                    Matcher m = ARRAY_ITEM.matcher(t);
                    if (!m.matches()) {
                        break;
                    }
                    String itemText = m.group(1).trim();
                    items.add(parseScalar(itemText));
                    pos++;
                }
                return new NodeValue.ArrayValue(items);
            }
            // 对象：key: value
            LinkedHashMap<String, NodeValue> obj = new LinkedHashMap<>();
            while (pos < lines.length) {
                String cur = lines[pos];
                String t = cur.strip();
                if (t.isEmpty() || t.startsWith("#")) {
                    pos++;
                    continue;
                }
                if (ARRAY_ITEM.matcher(t).matches()) {
                    break;
                }
                Matcher m = KEY_VALUE.matcher(t);
                if (!m.find()) {
                    throw new ConversionException("无法解析的 YAML 行: " + cur);
                }
                String key = m.group(1).trim();
                String value = m.group(2).trim();
                if (value.isEmpty()) {
                    // 嵌套块
                    pos++;
                    obj.put(key, parseBlock(depth + 1));
                } else {
                    obj.put(key, parseScalar(value));
                    pos++;
                }
            }
            return new NodeValue.ObjectValue(obj);
        }

        private static NodeValue parseScalar(String text) {
            if (text.equals("null") || text.equals("~")) {
                return NodeValue.NULL;
            }
            if (text.equals("true")) {
                return new NodeValue.BoolValue(true);
            }
            if (text.equals("false")) {
                return new NodeValue.BoolValue(false);
            }
            // 数字
            if (text.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) {
                try {
                    double d = Double.parseDouble(text);
                    return new NodeValue.NumberValue(d, text);
                } catch (NumberFormatException ignored) {
                    // fall through to string
                }
            }
            // 去引号
            if (text.startsWith("\"") && text.endsWith("\"") && text.length() >= 2) {
                return new NodeValue.StringValue(text.substring(1, text.length() - 1));
            }
            return new NodeValue.StringValue(text);
        }
    }
}