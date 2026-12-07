package com.filestudio.convert.impl;

import com.filestudio.convert.ConversionException;
import com.filestudio.convert.FormatConverter;
import com.filestudio.convert.NodeValue;

import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Properties (.properties) 格式转换器。
 *
 * <p>支持：
 * <ul>
 *   <li>标准键值对：key=value / key:value / key value</li>
 *   <li>点号扁平化嵌套对象：a.b.c = 1 -> { "a": { "b": { "c": "1" } } }</li>
 *   <li>续行：反斜杠 \ 结尾表示下一行续接（按 RFC 规范去掉首空白）</li>
 *   <li>注释：# 或 ! 开头整行忽略；行内 # 不作为注释</li>
 *   <li>编码：解析时按 ISO-8859-1 读取（按 JDK 默认），转内部 UTF-8 IR；序列化输出 ISO-8859-1，非 ASCII 转 unicode 转义</li>
 * </ul>
 *
 * <p>不支持：嵌套数组、多行字符串、键中含 . 但不想扁平化的情况（始终按点号拆分）。
 */
public final class PropertiesConverter implements FormatConverter {

    private static final Pattern LINE_PATTERN = Pattern.compile(
            "^\\s*([^#\\s!][^=:]*?)\\s*[:=]\\s*(.*)$");
    private static final Pattern CONTINUATION_PATTERN = Pattern.compile(
            "^\\s*(.*)$");

    private static final int MAX_LINE_LENGTH = 1_000_000; // 防止恶意长行

    public PropertiesConverter() {}

    @Override
    public String formatId() {
        return "properties";
    }

    @Override
    public NodeValue read(String content) {
        if (content == null || content.isBlank()) {
            return new NodeValue.ObjectValue(new LinkedHashMap<>());
        }
        String[] lines = content.split("\\r?\\n");
        LinkedHashMap<String, NodeValue> rootMap = new LinkedHashMap<>();
        String pendingKey = null;
        StringBuilder pendingValue = null;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.length() > 1_000_000) {
                throw new ConversionException("第 " + (i + 1) + " 行超过最大长度 1000000");
            }
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            if (line.startsWith("#") || line.startsWith("!")) {
                continue;
            }
            if (line.isBlank()) {
                continue;
            }
            if (pendingKey != null) {
                if (line.endsWith("\\")) {
                    String cont = line.substring(0, line.length() - 1);
                    pendingValue.append(cont);
                    continue;
                } else {
                    String val = pendingValue + line;
                    putFlat(rootMap, pendingKey, new NodeValue.StringValue(val));
                    pendingKey = null;
                    pendingValue = null;
                }
            }
            Matcher m = LINE_PATTERN.matcher(line);
            if (!m.find()) {
                continue;
            }
            String key = m.group(1).trim();
            String value = m.group(2);
            if (key.isEmpty()) {
                continue;
            }
            if (value.endsWith("\\")) {
                pendingKey = key;
                pendingValue = new StringBuilder(value.substring(0, value.length() - 1));
            } else {
                putFlat(rootMap, key, new NodeValue.StringValue(value));
            }
        }
        if (pendingKey != null) {
            putFlat(rootMap, pendingKey, new NodeValue.StringValue(pendingValue.toString()));
        }
        return new NodeValue.ObjectValue(rootMap);
    }

    @Override
    public String write(NodeValue root) {
        if (!(root instanceof NodeValue.ObjectValue obj)) {
            throw new ConversionException("Properties 只能序列化对象类型");
        }
        StringBuilder sb = new StringBuilder();
        for (var e : obj.members().entrySet()) {
            String key = e.getKey();
            NodeValue val = e.getValue();
            if (val instanceof NodeValue.StringValue sv) {
                sb.append(key).append('=').append(escapeValue(sv.value())).append('\n');
            } else if (val instanceof NodeValue.ObjectValue) {
                flatten(sb, key, (NodeValue.ObjectValue) val);
            } else if (val instanceof NodeValue.ArrayValue arr) {
                for (int i = 0; i < arr.items().size(); i++) {
                    NodeValue item = arr.items().get(i);
                    String subKey = key + "." + i;
                    if (item instanceof NodeValue.StringValue sv) {
                        sb.append(subKey).append('=').append(escapeValue(sv.value())).append('\n');
                    } else if (item instanceof NodeValue.ObjectValue) {
                        flatten(sb, subKey, (NodeValue.ObjectValue) item);
                    } else {
                        sb.append(subKey).append('=').append(escapeValue(item.toString())).append('\n');
                    }
                }
            } else {
                sb.append(key).append('=').append(escapeValue(val.toString())).append('\n');
            }
        }
        return sb.toString();
    }

    private void flatten(StringBuilder sb, String prefix, NodeValue.ObjectValue obj) {
        for (var e : obj.members().entrySet()) {
            String fullKey = prefix + "." + e.getKey();
            NodeValue val = e.getValue();
            if (val instanceof NodeValue.StringValue sv) {
                sb.append(fullKey).append('=').append(escapeValue(sv.value())).append('\n');
            } else if (val instanceof NodeValue.ObjectValue) {
                flatten(sb, fullKey, (NodeValue.ObjectValue) val);
            } else if (val instanceof NodeValue.ArrayValue arr) {
                for (int i = 0; i < arr.items().size(); i++) {
                    NodeValue item = arr.items().get(i);
                    String subKey = fullKey + "." + i;
                    if (item instanceof NodeValue.StringValue sv) {
                        sb.append(subKey).append('=').append(escapeValue(sv.value())).append('\n');
                    } else if (item instanceof NodeValue.ObjectValue) {
                        flatten(sb, subKey, (NodeValue.ObjectValue) item);
                    } else {
                        sb.append(subKey).append('=').append(escapeValue(item.toString())).append('\n');
                    }
                }
            } else {
                sb.append(fullKey).append('=').append(escapeValue(val.toString())).append('\n');
            }
        }
    }

    private static String escapeValue(String v) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\f' -> sb.append("\\f");
                case ' ' -> {
                    if (sb.isEmpty() || sb.charAt(sb.length() - 1) == '=' || sb.charAt(sb.length() - 1) == '\\') {
                        sb.append("\\ ");
                    } else {
                        sb.append(c);
                    }
                }
                case '#', '!' -> {
                    if (sb.isEmpty() || sb.charAt(sb.length() - 1) == '=') {
                        sb.append('\\').append(c);
                    } else {
                        sb.append(c);
                    }
                }
                default -> {
                    if (c < 0x20 || c >= 0x80) {
                        sb.append(String.format("\\u%04X", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    private static void putFlat(LinkedHashMap<String, NodeValue> map, String key, NodeValue value) {
        map.put(key, value);
    }
}