package com.leqiwl.novel.util;

import cn.hutool.core.util.StrUtil;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 模板用的文本处理工具：把可能带 HTML 的简介转成单行纯文本摘要，
 * 避免列表里出现 &lt;p&gt; 之类的标签文本。
 */
@Component("textUtil")
public class TextSummaryUtil {

    private static final Pattern TAG = Pattern.compile("(?is)<[^>]+>");
    private static final Pattern BLANK = Pattern.compile("\\s+");

    public String summary(String html) {
        if (StrUtil.isBlank(html)) {
            return "";
        }
        String text = TAG.matcher(html).replaceAll(" ");
        text = text.replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "\u003c")
                .replace("&gt;", "\u003e");
        return BLANK.matcher(text).replaceAll(" ").trim();
    }
}
