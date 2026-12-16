package com.med.security;

/**
 * 审计用的线程上下文（F1-06）。
 *
 * <p>登录接口没有 token、拿不到 {@link LoginUser}，但「谁用哪个账号登录失败」恰恰是审计最需要的一条。
 * 控制器入口把账号名放进来，审计拦截器在 afterCompletion 里取走并清空。</p>
 */
public final class AuditContext {

    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();
    /** 登录成功后的完整操作人信息（失败时只有 username）。 */
    private static final ThreadLocal<Actor> ACTOR = new ThreadLocal<>();

    private AuditContext() {
    }

    /** 登录成功时填充，让「登录」这条审计也带上姓名/角色/团队。 */
    public record Actor(Long userId, String username, String realName, String roleCode, String teamName) {
    }

    public static void setUsername(String username) {
        USERNAME.set(username);
    }

    public static String getUsername() {
        return USERNAME.get();
    }

    public static void setActor(Actor actor) {
        ACTOR.set(actor);
    }

    public static Actor getActor() {
        return ACTOR.get();
    }

    /** 必须在请求结束时清空，否则线程池复用会把上一个请求的账号带进来。 */
    public static void clear() {
        USERNAME.remove();
        ACTOR.remove();
    }
}
