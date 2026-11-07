package com.zyl.zaiagent.advisor;

import com.github.houbb.sensitive.word.bs.SensitiveWordBs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.advisor.api.*;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 敏感词拦截器
 * 在进入模型前扫描用户输入，命中敏感词(或正则)时按模式处理：
 * <ul>
 *   <li>BLOCK：直接短路返回拒绝响应，不再调用后续链与模型</li>
 *   <li>MASK ：将命中词替换为掩码后，继续调用后续链</li>
 * </ul>
 * 词库来源支持两种（可叠加）：
 * <ul>
 *   <li>内置词典：基于 houbb sensitive-word 库自带的大规模违禁词词典，无需手动传词，
 *       使用 {@code new SensitiveWordAdvisor()} 或 {@link #withBuiltInDictionary}</li>
 *   <li>手动词表/正则：构造时传入，兼容原有用法</li>
 * </ul>
 * 用法（装配到 ChatClient）：
 * <pre>
 * // 推荐：直接使用工具内置词典
 * ChatClient.builder(chatModel)
 *     .defaultAdvisors(new SensitiveWordAdvisor())
 *     .build();
 * </pre>
 */
@Slf4j
public class SensitiveWordAdvisor implements CallAroundAdvisor, StreamAroundAdvisor {

    /** 命中处理模式 */
    public enum Mode {
        /** 拦截：命中即拒绝整个请求 */
        BLOCK,
        /** 脱敏：命中词替换为掩码后继续 */
        MASK
    }

    /** 默认拒绝提示语 */
    private static final String DEFAULT_DENIED_MESSAGE = "您的输入包含敏感内容，已被拦截。";

    /** 默认掩码字符 */
    private static final char DEFAULT_MASK_CHAR = '*';

    private final Set<String> sensitiveWords;

    private final List<Pattern> patterns;

    /** 内置违禁词词典（工具自带），为 null 表示不启用 */
    private final boolean useBuiltInDictionary;

    private final Mode mode;

    private final String deniedMessage;

    private final char maskChar;

    private final int order;

    /** 默认：启用工具内置词典，命中即拦截 */
    public SensitiveWordAdvisor() {
        this(true, Mode.BLOCK, DEFAULT_DENIED_MESSAGE, DEFAULT_MASK_CHAR, 0, null);
    }

    /** 工具内置词典 + 可选补充词：不传词也具备完整违禁词校验能力 */
    public static SensitiveWordAdvisor withBuiltInDictionary(Mode mode, int order, String... extraWords) {
        return new SensitiveWordAdvisor(true, mode, DEFAULT_DENIED_MESSAGE, DEFAULT_MASK_CHAR, order,
                null, extraWords);
    }

    /** 仅手动词表（不启用内置词典） */
    public SensitiveWordAdvisor(String... sensitiveWords) {
        this(false, Mode.BLOCK, DEFAULT_DENIED_MESSAGE, DEFAULT_MASK_CHAR, 0, null, sensitiveWords);
    }

    public SensitiveWordAdvisor(Mode mode, int order, String... sensitiveWords) {
        this(false, mode, DEFAULT_DENIED_MESSAGE, DEFAULT_MASK_CHAR, order, null, sensitiveWords);
    }

    public SensitiveWordAdvisor(boolean useBuiltInDictionary, Mode mode, String deniedMessage, char maskChar,
                                int order, List<String> regexPatterns, String... sensitiveWords) {
        this.useBuiltInDictionary = useBuiltInDictionary;
        this.mode = (mode == null) ? Mode.BLOCK : mode;
        this.deniedMessage = (deniedMessage == null || deniedMessage.isBlank())
                ? DEFAULT_DENIED_MESSAGE : deniedMessage;
        this.maskChar = maskChar;
        this.order = order;

        this.sensitiveWords = new LinkedHashSet<>();
        if (sensitiveWords != null) {
            Arrays.stream(sensitiveWords)
                    .filter(w -> w != null && !w.isBlank())
                    .map(String::trim)
                    .forEach(this.sensitiveWords::add);
        }

        this.patterns = new ArrayList<>();
        if (regexPatterns != null) {
            regexPatterns.stream()
                    .filter(p -> p != null && !p.isBlank())
                    .map(p -> Pattern.compile(p, Pattern.CASE_INSENSITIVE))
                    .forEach(this.patterns::add);
        }
    }

    @Override
    public AdvisedResponse aroundCall(AdvisedRequest advisedRequest, CallAroundAdvisorChain chain) {
        AdvisedRequest processed = filter(advisedRequest);
        if (processed == null) {
            throw new AdvisorDeniedException(deniedMessage);
        }
        return chain.nextAroundCall(processed);
    }

    @Override
    public Flux<AdvisedResponse> aroundStream(AdvisedRequest advisedRequest, StreamAroundAdvisorChain chain) {
        AdvisedRequest processed = filter(advisedRequest);
        if (processed == null) {
            return Flux.error(new AdvisorDeniedException(deniedMessage));
        }
        return chain.nextAroundStream(processed);
    }

    /**
     * 处理用户输入。
     *
     * @return 继续链时返回(可能脱敏后的)请求；返回 null 表示应拦截(BLOCK 模式命中)
     */
    private AdvisedRequest filter(AdvisedRequest advisedRequest) {
        String userText = advisedRequest.userText();
        if (userText == null || userText.isEmpty()) {
            return advisedRequest;
        }

        String result = userText;
        boolean changed = false;

        // 1、手动词表检查
        Set<String> matchedWords = matchWords(result);
        if (!matchedWords.isEmpty()) {
            if (mode == Mode.BLOCK) {
                log.warn("敏感词拦截(BLOCK)：命中词={}", matchedWords);
                return null;
            }
            result = maskWords(result);
            changed = true;
        }

        // 2、正则检查
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(result);
            if (matcher.find()) {
                if (mode == Mode.BLOCK) {
                    log.warn("敏感词拦截(BLOCK)：命中正则={}", pattern.pattern());
                    return null;
                }
                result = matcher.replaceAll(m -> Matcher.quoteReplacement(
                        repeat(maskChar, m.group().length())));
                changed = true;
            }
        }

        // 3、工具内置词典检查
        if (useBuiltInDictionary) {
            SensitiveWordBs bs = DictionaryHolder.BS;
            if (bs.contains(result)) {
                if (mode == Mode.BLOCK) {
                    log.warn("敏感词拦截(BLOCK)：命中内置词典词=[{}]", bs.findFirst(result));
                    return null;
                }
                result = bs.replace(result);
                changed = true;
            }
        }

        if (mode == Mode.MASK && changed) {
            log.info("敏感词脱敏(MASK)：已替换命中内容");
            return AdvisedRequest.from(advisedRequest).userText(result).build();
        }
        return advisedRequest;
    }

    /**
     * 内置词典懒加载持有者：仅在首次启用时初始化，全局共享一份
     */
    private static final class DictionaryHolder {

        private static final SensitiveWordBs BS = SensitiveWordBs.newInstance()
                // 常见变体归一化：大小写/全半角/数字/中英文样式/重复字符
                .ignoreCase(true)
                .ignoreWidth(true)
                .ignoreNumStyle(true)
                .ignoreChineseStyle(true)
                .ignoreEnglishStyle(true)
                .ignoreRepeat(true)
                // 词库校验开关；手机号/邮箱/URL 等规则检查默认关闭，避免误拦正常对话，可按需开启
                .enableWordCheck(true)
                .enableNumCheck(false)
                .enableEmailCheck(false)
                .enableUrlCheck(false)
                .init();
    }

    /** 返回命中的词集合(忽略大小写) */
    private Set<String> matchWords(String text) {
        Set<String> matched = new LinkedHashSet<>();
        String lower = text.toLowerCase();
        for (String word : sensitiveWords) {
            if (lower.contains(word.toLowerCase())) {
                matched.add(word);
            }
        }
        return matched;
    }

    /** 将文本中所有敏感词替换为掩码 */
    private String maskWords(String text) {
        String result = text;
        for (String word : sensitiveWords) {
            Pattern p = Pattern.compile(Pattern.quote(word), Pattern.CASE_INSENSITIVE);
            result = p.matcher(result).replaceAll(Matcher.quoteReplacement(repeat(maskChar, word.length())));
        }
        return result;
    }

    private static String repeat(char c, int len) {
        return String.valueOf(c).repeat(Math.max(0, len));
    }

    @Override
    public String getName() {
        return this.getClass().getSimpleName();
    }

    @Override
    public int getOrder() {
        return this.order;
    }
}
