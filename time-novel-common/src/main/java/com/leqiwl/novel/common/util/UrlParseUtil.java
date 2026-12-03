package com.leqiwl.novel.common.util;

import cn.hutool.core.util.StrUtil;

import java.net.URI;

/**
 * @author 飞鸟不过江
 * @description:
 * @date 2022/2/4 0004 20:58
 */
public class UrlParseUtil {

    /**
     * 将页面里取到的链接还原成可请求的绝对地址。
     * 使用 URI.resolve 语义，保留源地址的协议、主机与端口，并正确解析相对路径。
     */
    public static String urlReduction(String baseUrl,String url){
        if(StrUtil.isBlank(url)){
            return url;
        }
        if(StrUtil.isBlank(baseUrl)){
            return url.trim();
        }
        String target = url.trim();
        if(target.startsWith("http://") || target.startsWith("https://")){
            return target;
        }
        try {
            URI base = URI.create(baseUrl.trim());
            URI resolved = base.resolve(target.replace(" ", "%20"));
            if(resolved.isAbsolute() && StrUtil.isNotBlank(resolved.getHost())){
                return resolved.toString();
            }
        }catch (Exception ignored) {
            // 链接含未编码字符等异常情况，回退到手工拼接
        }
        return manualReduction(baseUrl, target);
    }

    private static String manualReduction(String baseUrl,String url){
        String base = baseUrl.trim();
        String scheme = "http";
        String rest = base;
        int schemeIndex = base.indexOf("://");
        if(schemeIndex > 0){
            scheme = base.substring(0, schemeIndex);
            rest = base.substring(schemeIndex + 3);
        }
        if(url.startsWith("//")){
            return scheme + ":" + url;
        }
        int slashIndex = rest.indexOf('/');
        String authority = slashIndex >= 0 ? rest.substring(0, slashIndex) : rest;
        String path = slashIndex >= 0 ? rest.substring(slashIndex) : "/";
        if(url.startsWith("/")){
            return scheme + "://" + authority + url;
        }
        int lastSlash = path.lastIndexOf('/');
        String directory = lastSlash >= 0 ? path.substring(0, lastSlash + 1) : "/";
        return scheme + "://" + authority + directory + url;
    }
}
