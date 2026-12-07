package com.filestudio.convert.impl;

import com.filestudio.convert.ConversionException;
import com.filestudio.convert.FormatConverter;
import com.filestudio.convert.NodeValue;

import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * INI (.ini / .cfg) 格式转换器。
 *
 * <p>支持：
 * <ul>
 *   <li>section：[section]</li>
 *   <li>键值对：key = value</li>
 *   <li>注释：分号 {@code ;} 或井号 {@code #} 开头整行忽略</li>
 *   <li>空行忽略</li>
 *   <li>键与值不做额外转义（保持原始文本）</li>
 * </ul>
 *
 * <p>转换行为：
 * <ul>
 *   <li>INI → IR：无 section 的键值放在根对象；section 内键值放在对应子对象</li>
 *   <li>IR → INI：顶层对象为各 section，简单键值放 "[default]" section</li>
 * </ul>
 */
public final class IniConverter implements FormatConverter {

    private static final Pattern SECTION_PATTERN = Pattern.compile("^\\s*\\[([^\\]]+)\\]\\s*$");
    private static final Pattern KEY_VALUE_PATTERN = Pattern.compile("^\\s*([^=]+?)\\s*=\\s*(.*)$");
    private static final int MAX_LINE_LENGTH = 1_000_000;

    public IniConverter() {}

    @Override
    public String formatId() {
        return "ini";
    }

    @Override
    public NodeValue read(String content) {
        if (content == null || content.isBlank()) {
            return new NodeValue.ObjectValue(new LinkedHashMap<>());
        }
        LinkedHashMap<String, NodeValue> root = new LinkedHashMap<>();
        String currentSection = null;
        LinkedHashMap<String, NodeValue> sectionMap = new LinkedHashMap<>();
        // 先把根 section 也放进去，避免后序追加时找不到
        sectionMap = root;

        for (String rawLine : content.split("\\r?\\n")) {
            if (rawLine.length() > MAX_LINE_LENGTH) {
                throw new ConversionException("行超过最大长度 " + MAX_LINE_LENGTH);
            }
            String line = rawLine.endsWith("\r") ? rawLine.substring(0, rawLine.length() - 1) : rawLine;
            if (line.isBlank() || line.startsWith(";") || line.startsWith("#")) {
                continue;
            }
            Matcher sec = SECTION_PATTERN.matcher(line);
            if (sec.matches()) {
                currentSection = sec.group(1).trim();
                if (!root.containsKey(currentSection)) {
                    sectionMap = new LinkedHashMap<>();
                    root.put(currentSection, new NodeValue.ObjectValue(sectionMap));
                } else {
                    sectionMap = (LinkedHashMap<String, NodeValue>) ((NodeValue.ObjectValue) root.get(currentSection)).members();
                }
                continue;
            }
            Matcher kv = KEY_VALUE_PATTERN.matcher(line);
            if (kv.matches()) {
                String key = kv.group(1).trim();
                String value = kv.group(2);
                sectionMap.put(key, new NodeValue.StringValue(value));
            }
        }
        return new NodeValue.ObjectValue(root);
    }

    @Override
    public String write(NodeValue root) {
        if (!(root instanceof NodeValue.ObjectValue obj)) {
            throw new ConversionException("INI 只能序列化对象类型");
        }
        StringBuilder sb = new StringBuilder();
        LinkedHashMap<String, NodeValue> defaultSection = new LinkedHashMap<>();
        // 先收集简单键值（无 section）
        for (var e : obj.members().entrySet()) {
            if (!(e.getValue() instanceof NodeValue.ObjectValue)) {
                defaultSection.put(e.getKey(), e.getValue());
            }
        }
        // 写默认 section（如果有）
        if (!defaultSection.isEmpty()) {
            sb.append("[default]\n");
            for (var e : defaultSection.entrySet()) {
                sb.append(e.getKey()).append('=').append(valueToString(e.getValue())).append('\n');
            }
            sb.append('\n');
        }
        // 写其它 section
        for (var e : obj.members().entrySet()) {
            if (e.getValue() instanceof NodeValue.ObjectValue section) {
                sb.append('[').append(e.getKey()).append("]\n");
                for (var kv : section.members().entrySet()) {
                    sb.append(kv.getKey()).append('=').append(valueToString(kv.getValue())).append('\n');
                }
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    private static String valueToString(NodeValue v) {
        return switch (v) {
            case NodeValue.StringValue s -> s.value();
            case NodeValue.NumberValue n -> n.raw();
            case NodeValue.BoolValue b -> Boolean.toString(b.value());
            case NodeValue.NullValue n -> "";
            default -> v.toString();
        };
    }
}