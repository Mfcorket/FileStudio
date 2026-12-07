package com.filestudio.convert;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 转换引擎：协调源格式读取 → IR → 目标格式写出。
 *
 * <p>流程：
 * <ol>
 *   <li>识别源格式（扩展名/魔数）</li>
 *   <li>调用源转换器 read 得 IR</li>
 *   <li>调用目标转换器 write 得文本</li>
 *   <li>收集警告并输出</li>
 * </ol>
 */
public final class ConversionEngine {

    private final ConversionRegistry registry;

    /**
     * 创建转换引擎。
     *
     * @param registry 转换器注册表
     */
    public ConversionEngine(ConversionRegistry registry) {
        this.registry = registry;
    }

    /**
     * 转换文件。
     *
     * @param source      源文件
     * @param targetFormat 目标格式 id
     * @param output      输出文件
     * @return 转换结果（含警告）
     * @throws ConversionException 转换失败时抛出
     */
    public ConversionResult convert(File source, String targetFormat, File output) {
        String sourceFormat = detectFormat(source);
        if (!registry.contains(sourceFormat)) {
            throw new ConversionException("不支持转换源格式: " + sourceFormat);
        }
        if (!registry.contains(targetFormat)) {
            throw new ConversionException("不支持目标格式: " + targetFormat);
        }
        if (sourceFormat.equals(targetFormat)) {
            throw new ConversionException("源格式与目标格式相同");
        }

        String content = readContent(source);
        FormatConverter srcConverter = registry.get(sourceFormat);
        NodeValue ir = srcConverter.read(content);
        FormatConverter dstConverter = registry.get(targetFormat);
        String result = dstConverter.write(ir);

        List<String> warnings = new ArrayList<>();
        // 收集有损警告
        if (isLossy(sourceFormat, targetFormat, ir)) {
            warnings.add("转换可能存在信息损失：嵌套结构在目标格式中会被扁平化");
        }

        try {
            Files.writeString(output.toPath(), result, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ConversionException("无法写入输出文件: " + e.getMessage());
        }

        return new ConversionResult(sourceFormat, targetFormat, warnings, output.toPath());
    }

    private static String detectFormat(File file) {
        String name = file.getName().toLowerCase();
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return "unknown";
        }
        String ext = name.substring(dot + 1);
        // 归一化常见扩展名
        return switch (ext) {
            case "json" -> "json";
            case "yaml", "yml" -> "yaml";
            case "toml" -> "toml";
            case "csv" -> "csv";
            case "properties" -> "properties";
            case "ini", "cfg" -> "ini";
            default -> ext;
        };
    }

    private static String readContent(File file) {
        try {
            long size = file.length();
            if (size > 16 * 1024 * 1024) {
                throw new ConversionException("文件过大，超过 16MB 限制");
            }
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ConversionException("无法读取源文件: " + e.getMessage());
        }
    }

    private static boolean isLossy(String src, String dst, NodeValue ir) {
        // Properties/INI 不支持嵌套数组，JSON/YAML/TOML 可以
        if ((dst.equals("properties") || dst.equals("ini")) && containsNestedArray(ir)) {
            return true;
        }
        // TOML 顶层不能是数组
        if (dst.equals("toml") && ir instanceof NodeValue.ArrayValue) {
            return true;
        }
        return false;
    }

    private static boolean containsNestedArray(NodeValue v) {
        return switch (v) {
            case NodeValue.ArrayValue a -> true;
            case NodeValue.ObjectValue o -> o.members().values().stream().anyMatch(ConversionEngine::containsNestedArray);
            default -> false;
        };
    }

    /**
     * 转换结果。
     *
     * @param sourceFormat 源格式
     * @param targetFormat 目标格式
     * @param warnings     警告列表
     * @param outputPath   输出路径
     */
    public record ConversionResult(String sourceFormat, String targetFormat,
                                   List<String> warnings, Path outputPath) {}
}