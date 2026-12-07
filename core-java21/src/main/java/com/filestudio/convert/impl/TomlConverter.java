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
 * TOML 子集转换器（与 JSONConverter 可产出结构对齐）。
 *
 * <p>仅支持本工程能产出的 TOML 子集：
 * <ul>
 *   <li>顶层键值对：key = value</li>
 *   <li>表：[table] 与嵌套表 [table.sub]</li>
 *   <li>数组：key = [v1, v2, ...]</li>
 *   <li>字符串：基本引号与转义</li>
 *   <li>数字、布尔、数组内联表</li>
 * </ul>
 *
 * <p>不支持：日期时间、多行字符串、内联表、嵌套数组的数组、顶层数组。
 */
public final class TomlConverter implements FormatConverter {

    private static final Pattern TABLE = Pattern.compile("^\\s*\\[([^\\]]+)\\]\\s*$");
    private static final Pattern KEY_VALUE = Pattern.compile("^\\s*([^=]+?)\\s*=\\s*(.*)$");
    private static final int MAX_LINE_LENGTH = 1_000_000;
    private static final int MAX_DEPTH = 32;

    public TomlConverter() {}

    @Override
    public String formatId() {
        return "toml";
    }

    @Override
    public NodeValue read(String content) {
        if (content == null || content.isBlank()) {
            return new NodeValue.ObjectValue(new LinkedHashMap<>());
        }
        String[] lines = content.split("\\r?\\n");
        Parser p = new Parser(lines);
        return p.parse();
    }

    @Override
    public String write(NodeValue root) {
        StringBuilder sb = new StringBuilder();
        if (!(root instanceof NodeValue.ObjectValue)) {
            throw new ConversionException("TOML 顶层必须是对象");
        }
        writeTable(sb, (NodeValue.ObjectValue) root, "");
        return sb.toString();
    }

    private static void writeTable(StringBuilder sb, NodeValue.ObjectValue obj, String path) {
        List<String> scalars = new ArrayList<>();
        List<String> tables = new ArrayList<>();
        for (var e : obj.members().entrySet()) {
            if (isScalar(e.getValue())) {
                scalars.add(e.getKey() + " = " + scalarToString(e.getValue()));
            } else if (e.getValue() instanceof NodeValue.ArrayValue arr) {
                scalars.add(e.getKey() + " = " + arrayToString(arr));
            } else {
                tables.add(e.getKey());
            }
        }
        for (String s : scalars) {
            sb.append(s).append('\n');
        }
        for (String t : tables) {
            String newPath = path.isEmpty() ? t : path + "." + t;
            sb.append('\n').append('[').append(newPath).append("]\n");
            writeTable(sb, (NodeValue.ObjectValue) obj.members().get(t), newPath);
        }
    }

    private static boolean isScalar(NodeValue v) {
        return !(v instanceof NodeValue.ObjectValue) && !(v instanceof NodeValue.ArrayValue);
    }

    private static String scalarToString(NodeValue v) {
        return switch (v) {
            case NodeValue.StringValue s -> "\"" + escape(s.value()) + "\"";
            case NodeValue.NumberValue n -> n.raw();
            case NodeValue.BoolValue b -> Boolean.toString(b.value());
            case NodeValue.NullValue n -> "null";
            default -> v.toString();
        };
    }

    private static String arrayToString(NodeValue.ArrayValue arr) {
        List<String> items = new ArrayList<>();
        for (NodeValue v : arr.items()) {
            items.add(scalarToString(v));
        }
        return "[" + String.join(", ", items) + "]";
    }

    private static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static final class Parser {
        private final String[] lines;
        private int pos = 0;
        private LinkedHashMap<String, NodeValue> root = new LinkedHashMap<>();
        private LinkedHashMap<String, NodeValue> current = root;

        Parser(String[] lines) {
            this.lines = lines;
        }

        NodeValue parse() {
            while (pos < lines.length) {
                String raw = lines[pos];
                if (raw.length() > MAX_LINE_LENGTH) {
                    throw new ConversionException("行超过最大长度 " + MAX_LINE_LENGTH);
                }
                String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
                if (line.isBlank() || line.startsWith("#")) {
                    pos++;
                    continue;
                }
                Matcher tm = TABLE.matcher(line);
                if (tm.matches()) {
                    String path = tm.group(1).trim();
                    current = root;
                    // 创建嵌套表
                    String[] parts = path.split("\\.");
                    for (String part : parts) {
                        if (!current.containsKey(part)) {
                            current.put(part, new NodeValue.ObjectValue(new LinkedHashMap<>()));
                        }
                        current = (LinkedHashMap<String, NodeValue>) ((NodeValue.ObjectValue) current.get(part)).members();
                    }
                    pos++;
                    continue;
                }
                Matcher kv = KEY_VALUE.matcher(line);
                if (kv.matches()) {
                    String key = kv.group(1).trim();
                    String value = kv.group(2).trim();
                    current.put(key, parseValue(value));
                    pos++;
                    continue;
                }
                // 非表非键值：跳过（宽松）
                pos++;
            }
            return new NodeValue.ObjectValue(root);
        }

        private static NodeValue parseValue(String text) {
            if (text.equals("true")) {
                return new NodeValue.BoolValue(true);
            }
            if (text.equals("false")) {
                return new NodeValue.BoolValue(false);
            }
            if (text.equals("null") || text.equals("~")) {
                return NodeValue.NULL;
            }
            // 数组
            if (text.startsWith("[") && text.endsWith("]")) {
                String inner = text.substring(1, text.length() - 1).trim();
                if (inner.isEmpty()) {
                    return new NodeValue.ArrayValue(List.of());
                }
                List<NodeValue> items = new ArrayList<>();
                for (String part : inner.split(",")) {
                    items.add(parseValue(part.trim()));
                }
                return new NodeValue.ArrayValue(items);
            }
            // 字符串
            if (text.startsWith("\"") && text.endsWith("\"") && text.length() >= 2) {
                return new NodeValue.StringValue(unescape(text.substring(1, text.length() - 1)));
            }
            // 数字
            if (text.matches("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) {
                try {
                    double d = Double.parseDouble(text);
                    return new NodeValue.NumberValue(d, text);
                } catch (NumberFormatException ignored) {
                    // fall through
                }
            }
            return new NodeValue.StringValue(text);
        }

        private static String unescape(String s) {
            return s.replace("\\\"", "\"").replace("\\\\", "\\");
        }
    }
}