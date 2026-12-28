package com.netease.http.util;

import org.springframework.util.StringUtils;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 目标 OSS 对象名生成工具。
 *
 * 每个任务生成一个以时间戳结尾的唯一对象名，避免同名文件互相覆盖。
 */
public final class S3ObjectNameUtil {
    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final AtomicLong LAST_TIMESTAMP = new AtomicLong();

    private S3ObjectNameUtil() {
    }

    /**
     * @param fileName 原文件名
     * @param id 任务 id，仅在 fileName 为空时作为名称主体
     * @param fallback 兜底名称
     * @param index 任务在批次中的位置，仅在名称仍冲突时使用
     * @param usedNames 已生成名称集合
     * @return 唯一目标对象名
     */
    public static String generate(String fileName, String id, String fallback, int index, Set<String> usedNames) {
        String name = fileName;
        if (!StringUtils.hasText(name)) {
            name = id;
        }
        if (!StringUtils.hasText(name)) {
            name = fallback;
        }
        if (!StringUtils.hasText(name)) {
            name = "file_" + index;
        }
        name = sanitizeObjectName(name);

        String timestamp = nextTimestamp();
        String candidate = appendSuffix(name, timestamp);
        int sequence = 0;
        while (usedNames.contains(candidate)) {
            candidate = appendSuffix(name, timestamp + "_" + sequence++);
        }
        usedNames.add(candidate);
        return candidate;
    }

    public static String sanitizeObjectName(String name) {
        String result = name.trim();
        return result.replace('/', '_').replace('\\', '_');
    }

    public static String lastPathSegment(String url) {
        if (!StringUtils.hasText(url)) {
            return "";
        }
        try {
            String path = URI.create(url).getPath();
            int index = path == null ? -1 : path.lastIndexOf('/');
            return index >= 0 ? path.substring(index + 1) : path;
        } catch (Exception e) {
            return "";
        }
    }

    private static String appendSuffix(String name, String suffix) {
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            return name.substring(0, dot) + "_" + suffix + name.substring(dot);
        }
        return name + "_" + suffix;
    }

    private static String nextTimestamp() {
        long now = System.currentTimeMillis();
        long timestamp = LAST_TIMESTAMP.updateAndGet(previous -> Math.max(now, previous + 1));
        return TIMESTAMP_FORMATTER.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
    }
}
