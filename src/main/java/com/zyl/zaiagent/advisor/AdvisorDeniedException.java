package com.zyl.zaiagent.advisor;

/**
 * Advisor 拦截异常
 * 权限校验/敏感词等 BLOCK 型拦截命中时抛出，由上层应用捕获并决定返回内容。
 * 不返回伪造响应，避免 .entity() 结构化输出路径下纯文本无法反序列化为 JSON 而报错。
 */
public class AdvisorDeniedException extends RuntimeException {

    public AdvisorDeniedException(String message) {
        super(message);
    }

}
