package com.filestudio.convert;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 转换器注册表：按格式 id 查找对应的 {@link FormatConverter} 实例。
 *
 * <p>内置默认注册表（json/yaml/toml/csv/properties/ini），可追加或替换。
 */
public final class ConversionRegistry {

    private final Map<String, FormatConverter> converters = new LinkedHashMap<>();

    /**
     * 创建空注册表（需手动注册）。
     */
    public ConversionRegistry() {}

    /**
     * 创建内置默认注册表。
     *
     * @return 包含 json/yaml/toml/csv/properties/ini 的注册表
     */
    public static ConversionRegistry defaultRegistry() {
        ConversionRegistry r = new ConversionRegistry();
        r.register(new com.filestudio.convert.impl.JsonConverter());
        r.register(new com.filestudio.convert.impl.YamlConverter());
        r.register(new com.filestudio.convert.impl.TomlConverter());
        r.register(new com.filestudio.convert.impl.CsvConverter());
        r.register(new com.filestudio.convert.impl.PropertiesConverter());
        r.register(new com.filestudio.convert.impl.IniConverter());
        return r;
    }

    /**
     * 注册一个转换器。同 id 会被后者覆盖。
     *
     * @param converter 转换器实例
     */
    public void register(FormatConverter converter) {
        converters.put(converter.formatId(), converter);
    }

    /**
     * 按 id 查找转换器。
     *
     * @param formatId 格式标识（如 "json"）
     * @return 对应转换器，未注册时为 null
     */
    public FormatConverter get(String formatId) {
        return converters.get(formatId);
    }

    /**
     * 所有已注册格式 id。
     *
     * @return 不可变集合
     */
    public Set<String> registeredIds() {
        return Set.copyOf(converters.keySet());
    }

    /**
     * 是否已注册指定格式。
     *
     * @param formatId 格式标识
     * @return 是否已注册
     */
    public boolean contains(String formatId) {
        return converters.containsKey(formatId);
    }
}