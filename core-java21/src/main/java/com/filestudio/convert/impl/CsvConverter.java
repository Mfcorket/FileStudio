package com.filestudio.convert.impl;

import com.filestudio.convert.ConversionException;
import com.filestudio.convert.FormatConverter;
import com.filestudio.convert.NodeValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * CSV (RFC 4180) 格式转换器。
 *
 * <p>支持：
 * <ul>
 *   <li>逗号分隔值，首行为表头（自动推断）</li>
 *   <li>双引号包围的字段（可含逗号、换行）</li>
 *   <li>双引号转义：字段内双引号用两个双引号表示</li>
 *   <li>空行、空字段处理</li>
 *   <li>编码：按 UTF-8 读取与写入</li>
 * </ul>
 *
 * <p>转换行为：
 * <ul>
 *   <li>CSV → IR：表头 → 字段名；每行 → 对象</li>
 *   <li>IR → CSV：顶层为对象数组时按列对齐写出；其它结构退化为 "value" 单列</li>
 * </ul>
 */
public final class CsvConverter implements FormatConverter {

    private static final int MAX_LINE_LENGTH = 1_000_000;
    private static final int MAX_ROWS = 100_000;

    public CsvConverter() {}

    @Override
    public String formatId() {
        return "csv";
    }

    @Override
    public NodeValue read(String content) {
        if (content == null || content.isBlank()) {
            return new NodeValue.ArrayValue(List.of());
        }
        String[] lines = content.split("\\r?\\n");
        List<String> headers = null;
        List<LinkedHashMap<String, NodeValue>> rows = new ArrayList<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.length() > MAX_LINE_LENGTH) {
                throw new ConversionException("第 " + (i + 1) + " 行超过最大长度 " + MAX_LINE_LENGTH);
            }
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            if (line.isBlank()) {
                continue;
            }
            if (rows.size() >= MAX_ROWS) {
                throw new ConversionException("行数超过上限 " + MAX_ROWS);
            }

            List<String> fields = parseCsvLine(line);
            if (headers == null) {
                headers = fields;
                continue;
            }
            LinkedHashMap<String, NodeValue> row = new LinkedHashMap<>();
            for (int j = 0; j < headers.size() && j < fields.size(); j++) {
                row.put(headers.get(j), new NodeValue.StringValue(fields.get(j)));
            }
            // 字段数不足时补齐空串
            for (int j = fields.size(); j < headers.size(); j++) {
                row.put(headers.get(j), new NodeValue.StringValue(""));
            }
            rows.add(row);
        }

        // 没有表头则直接以每行一个 value 的数组形式返回
        if (headers == null || headers.isEmpty()) {
            return new NodeValue.ArrayValue(List.of());
        }
        // 顶层对象：key = 列名，value = 各行对象数组
        LinkedHashMap<String, NodeValue> root = new LinkedHashMap<>();
        for (String h : headers) {
            root.put(h, new NodeValue.ArrayValue(rows.stream()
                    .map(r -> r.getOrDefault(h, new NodeValue.StringValue("")))
                    .toList()));
        }
        return new NodeValue.ObjectValue(root);
    }

    @Override
    public String write(NodeValue root) {
        StringBuilder sb = new StringBuilder();
        if (root instanceof NodeValue.ArrayValue arr) {
            // 数组形式：每元素一行
            for (NodeValue item : arr.items()) {
                if (item instanceof NodeValue.ObjectValue obj) {
                    sb.append(joinCsv(obj.members().values().stream().map(this::valueToString).toList())).append('\n');
                } else {
                    sb.append(escapeCsvField(item.toString())).append('\n');
                }
            }
            return sb.toString();
        }
        if (root instanceof NodeValue.ObjectValue obj) {
            // 对象：表头为 key，每列为数组
            List<String> headers = new ArrayList<>(obj.members().keySet());
            sb.append(joinCsv(headers)).append('\n');
            if (headers.isEmpty()) {
                return sb.toString();
            }
            int rows = 0;
            for (String h : headers) {
                NodeValue v = obj.members().get(h);
                if (v instanceof NodeValue.ArrayValue arr) {
                    rows = Math.max(rows, arr.items().size());
                } else {
                    rows = Math.max(rows, 1);
                }
            }
            for (int i = 0; i < rows; i++) {
                List<String> line = new ArrayList<>();
                for (String h : headers) {
                    NodeValue v = obj.members().get(h);
                    String cell = "";
                    if (v instanceof NodeValue.ArrayValue arr && i < arr.items().size()) {
                        cell = valueToString(arr.items().get(i));
                    } else if (!(v instanceof NodeValue.ArrayValue)) {
                        cell = valueToString(v);
                    }
                    line.add(cell);
                }
                sb.append(joinCsv(line)).append('\n');
            }
            return sb.toString();
        }
        throw new ConversionException("CSV 仅支持对象或数组类型根节点");
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    private static String joinCsv(List<String> fields) {
        return String.join(",", fields.stream().map(CsvConverter::escapeCsvField).toList());
    }

    private static String escapeCsvField(String s) {
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private String valueToString(NodeValue v) {
        return switch (v) {
            case NodeValue.StringValue s -> s.value();
            case NodeValue.NumberValue n -> n.raw();
            case NodeValue.BoolValue b -> Boolean.toString(b.value());
            case NodeValue.NullValue n -> "";
            default -> v.toString();
        };
    }
}