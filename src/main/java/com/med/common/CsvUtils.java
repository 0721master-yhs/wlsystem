package com.med.common;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 极简 CSV 读写（RFC 4180 的最小可用实现）。
 *
 * <p>导出的表格统一用「UTF-8 + BOM」输出：不加 BOM 时 Excel 按本地编码打开，
 * 中文会变成乱码；导入时也容忍用户用 Excel 另存的带 BOM 文件。
 */
public final class CsvUtils {

    /** UTF-8 BOM，Excel 靠它识别编码 */
    public static final byte[] BOM = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};

    private CsvUtils() {
    }

    /**
     * 解析 CSV 文本为行列表。
     *
     * <p>支持双引号包裹、引号内逗号与换行、{@code ""} 转义；行尾多余的 \r 会被去掉。
     */
    public static List<List<String>> parse(String text) {
        List<List<String>> rows = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return rows;
        }
        if (text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }
        List<String> row = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    cell.append(c);
                }
                continue;
            }
            switch (c) {
                case '"' -> quoted = true;
                case ',' -> {
                    row.add(cell.toString());
                    cell.setLength(0);
                }
                case '\r' -> {
                    // 交给 \n 处理，兼容 CRLF
                }
                case '\n' -> {
                    row.add(cell.toString());
                    cell.setLength(0);
                    rows.add(row);
                    row = new ArrayList<>();
                }
                default -> cell.append(c);
            }
        }
        row.add(cell.toString());
        rows.add(row);

        // 去掉完全空白的尾部行
        List<List<String>> result = new ArrayList<>();
        for (List<String> r : rows) {
            boolean blank = r.stream().allMatch(v -> v == null || v.isBlank());
            if (!blank) {
                result.add(r);
            }
        }
        return result;
    }

    /** 一格转义：含逗号、引号、换行时加引号，内部引号翻倍 */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        String v = value;
        if (v.isEmpty()) {
            return "";
        }
        boolean needQuote = v.indexOf(',') >= 0 || v.indexOf('"') >= 0
                || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0;
        // 以 = + - @ 开头的值，Excel 会当公式执行，前面加单引号（CSV 注入防护）
        if (v.charAt(0) == '=' || v.charAt(0) == '+' || v.charAt(0) == '-'
                || v.charAt(0) == '@') {
            v = "'" + v;
        }
        if (!needQuote) {
            return v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    /** 一行拼成 CSV（不含行尾） */
    public static String line(List<?> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escape(cells.get(i) == null ? "" : String.valueOf(cells.get(i))));
        }
        return sb.toString();
    }

    /** 带 BOM 的 CSV 字节，文件名与内容用 \r\n 行尾（Excel 友好） */
    public static byte[] toBytes(List<List<?>> rows) {
        StringBuilder sb = new StringBuilder();
        for (List<?> row : rows) {
            sb.append(line(row)).append("\r\n");
        }
        byte[] body = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[BOM.length + body.length];
        System.arraycopy(BOM, 0, out, 0, BOM.length);
        System.arraycopy(body, 0, out, BOM.length, body.length);
        return out;
    }
}
