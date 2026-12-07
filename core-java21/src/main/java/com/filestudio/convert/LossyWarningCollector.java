package com.filestudio.convert;

import java.util.ArrayList;
import java.util.List;

/**
 * 收集转换过程中的有损警告。
 *
 * <p>当前实现为简单列表封装，供 {@link ConversionEngine} 在转换时填充并随结果返回。
 */
public final class LossyWarningCollector {

    private final List<String> warnings = new ArrayList<>();

    /**
     * 添加一条警告。
     *
     * @param message 警告内容
     */
    public void addWarning(String message) {
        warnings.add(message);
    }

    /**
     * 获取所有警告（不可变副本）。
     *
     * @return 警告列表
     */
    public List<String> getWarnings() {
        return List.copyOf(warnings);
    }

    /**
     * 清空警告。
     */
    public void clear() {
        warnings.clear();
    }
}