package com.med.common;

/**
 * LIKE 模糊查询关键字转义。
 *
 * <p>用户输入的 {@code %}、{@code _} 在 LIKE 里是通配符，{@code !} 是转义符本身：
 * 不转义时搜一个 {@code %} 会把整张表都搜出来。SQL 里统一写成
 * {@code LIKE CONCAT('%', #{keyword}, '%') ESCAPE '!'}，关键字先过这里转义。</p>
 */
public final class SqlLike {

    private SqlLike() {
    }

    /** 转义 LIKE 通配符（配合 ESCAPE '!' 使用）；null 原样返回。 */
    public static String escape(String keyword) {
        if (keyword == null) {
            return null;
        }
        return keyword.replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
