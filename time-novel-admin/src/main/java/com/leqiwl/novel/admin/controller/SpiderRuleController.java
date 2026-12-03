package com.leqiwl.novel.admin.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.leqiwl.novel.common.base.ApiResult;
import com.leqiwl.novel.domain.dto.CrawlerRuleEditInDto;
import com.leqiwl.novel.domain.dto.CrawlerRuleEditOutDto;
import com.leqiwl.novel.domain.dto.XpathTestInDto;
import com.leqiwl.novel.domain.dto.XpathTestOutDto;
import com.leqiwl.novel.domain.entify.crawler.CrawlerRule;
import com.leqiwl.novel.service.CrawlerRuleService;
import com.leqiwl.novel.service.JobRemoteService;
import com.leqiwl.novel.service.SiteStatisticsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author: 飞鸟不过江
 * @Date: 2022/1/29 15:51
 * @Description:
 */
@Slf4j
@Controller
@RequestMapping("/rule")
public class SpiderRuleController {

    @Resource
    private CrawlerRuleService crawlerRuleService;

    @Resource
    private SiteStatisticsService siteStatisticsService;

    @Resource
    private JobRemoteService jobRemoteService;


    @GetMapping("/view")
    public String getRuleView(){
        return "view/spider/rule";
    }

    @GetMapping("/testView")
    public String getTestView(){
        return "view/spider/ruleTest";
    }

    @GetMapping("/monitorView")
    public String getMonitorView(){
        return "view/spider/monitor";
    }

    @PostMapping("/monitorData")
    @ResponseBody
    public ApiResult<?> monitorData(){
        return ApiResult.ok(siteStatisticsService.monitor());
    }

    @PostMapping("/runRule")
    @ResponseBody
    public ApiResult<?> runRule(@RequestParam String ruleId){
        if(StrUtil.isBlank(ruleId)){
            return ApiResult.fail("ruleId不能为空");
        }
        CrawlerRule rule = crawlerRuleService.getByRuleId(ruleId);
        if(StrUtil.isBlank(rule.getRuleId())){
            return ApiResult.fail("没有找到该采集规则");
        }
        jobRemoteService.startRuleAsync(rule);
        return ApiResult.ok("已提交采集任务，请稍后查看数据变化");
    }


    @GetMapping({"/edit","/edit/{ruleId}"})
    public String getRuleEditView(@PathVariable(required = false) String ruleId, Model model){
        if(StrUtil.isNotBlank(ruleId)){
            CrawlerRule crawlerRule = crawlerRuleService.getByRuleId(ruleId);
            CrawlerRuleEditOutDto crawlerRuleEditOutDto = new CrawlerRuleEditOutDto();
            BeanUtil.copyProperties(crawlerRule,crawlerRuleEditOutDto);
            BeanUtil.copyProperties(crawlerRule.getContentRule(),crawlerRuleEditOutDto);
            BeanUtil.copyProperties(crawlerRule.getDetailRule(),crawlerRuleEditOutDto);
            BeanUtil.copyProperties(crawlerRule.getListRule(),crawlerRuleEditOutDto);
            crawlerRuleEditOutDto.setContentNameRule(crawlerRule.getContentRule().getNameRule());
            model.addAttribute("ruleData",crawlerRuleEditOutDto);
        }
        return "view/spider/ruleEdit";
    }


    @GetMapping("/copy/{ruleId}")
    public String getRuleCopyView(@PathVariable(required = false) String ruleId, Model model){
        if(StrUtil.isNotBlank(ruleId)){
            CrawlerRule crawlerRule = crawlerRuleService.getByRuleId(ruleId);
            CrawlerRuleEditOutDto crawlerRuleEditOutDto = new CrawlerRuleEditOutDto();
            BeanUtil.copyProperties(crawlerRule,crawlerRuleEditOutDto);
            BeanUtil.copyProperties(crawlerRule.getContentRule(),crawlerRuleEditOutDto);
            BeanUtil.copyProperties(crawlerRule.getDetailRule(),crawlerRuleEditOutDto);
            BeanUtil.copyProperties(crawlerRule.getListRule(),crawlerRuleEditOutDto);
            crawlerRuleEditOutDto.setContentNameRule(crawlerRule.getContentRule().getNameRule());
            crawlerRuleEditOutDto.setRuleId(null);
            model.addAttribute("ruleData",crawlerRuleEditOutDto);
        }
        return "view/spider/ruleEdit";
    }

    @PostMapping("/add")
    @ResponseBody
    public ApiResult<?> ruleAdd(@RequestBody @Validated CrawlerRuleEditInDto crawlerRuleEditInDto){
        CrawlerRule crawlerRule = crawlerRuleService.saveRule(crawlerRuleEditInDto);
        if(null != crawlerRule){
            return ApiResult.ok(crawlerRule.getRuleId());
        }
        return ApiResult.fail("save fail");
    }


    @PostMapping("/ruleTest")
    @ResponseBody
    public  ApiResult<?> ruleTest(@RequestBody @Validated CrawlerRuleEditInDto crawlerRuleEditInDto){
        String testResult = crawlerRuleService.ruleTest(crawlerRuleEditInDto);
        log.info(testResult);
        return ApiResult.ok(testResult);
    }


    @PostMapping("/xpathTest")
    @ResponseBody
    public  ApiResult<?> xpathTest(@RequestBody @Validated XpathTestInDto xpathTestInDto){
        XpathTestOutDto xpathTestOutDto = crawlerRuleService.xpathTest(xpathTestInDto);
        log.info("test result:{}",xpathTestOutDto);
        return ApiResult.ok(xpathTestOutDto);
    }


    @PostMapping("/getAllRule")
    @ResponseBody
    public ApiResult<?> getAllRule(){
        List<CrawlerRule> allRules = crawlerRuleService.getAll();
        return ApiResult.ok(allRules);
    }

    @PostMapping("/import")
    @ResponseBody
    public ApiResult<?> importRule(@RequestBody String json){
        if(StrUtil.isBlank(json)){
            return ApiResult.fail("请粘贴采集器配置");
        }
        CrawlerRule crawlerRule;
        try {
            crawlerRule = JSONUtil.toBean(json, CrawlerRule.class);
        }catch (Exception e){
            log.warn("采集器配置解析失败:{}", e.getMessage());
            return ApiResult.fail("配置不是合法的 JSON，请检查格式");
        }
        CrawlerRule saved = crawlerRuleService.importRule(crawlerRule);
        if(null == saved){
            return ApiResult.fail("配置缺少必填项：ruleName、listRule、detailRule、contentRule 及 listRule.sourceUrl");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("ruleId", saved.getRuleId());
        data.put("ruleName", saved.getRuleName());
        return ApiResult.ok(data);
    }

    @PostMapping("/export")
    @ResponseBody
    public ApiResult<?> exportRule(@RequestParam String ruleId){
        if(StrUtil.isBlank(ruleId)){
            return ApiResult.fail("ruleId不能为空");
        }
        CrawlerRule crawlerRule = crawlerRuleService.getByRuleId(ruleId);
        if(StrUtil.isBlank(crawlerRule.getId())){
            return ApiResult.fail("没有找到该采集器");
        }
        return ApiResult.ok((Object) JSONUtil.toJsonPrettyStr(crawlerRule));
    }


    @PostMapping("/delRule")
    @ResponseBody
    public ApiResult<?> delRule(@RequestParam String ruleId){
        if(StrUtil.isBlank(ruleId)){
            return ApiResult.fail("ruleId不能为空");
        }
        crawlerRuleService.delRule(ruleId);
        return ApiResult.ok("success");
    }

    @PostMapping("/closeRule")
    @ResponseBody
    public ApiResult<?> closeRule(@RequestParam String ruleId){
        if(StrUtil.isBlank(ruleId)){
            return ApiResult.fail("ruleId不能为空");
        }
        crawlerRuleService.enableRule(ruleId,0);
        return ApiResult.ok("success");
    }

    @PostMapping("/openRule")
    @ResponseBody
    public ApiResult<?> openRule(@RequestParam String ruleId){
        if(StrUtil.isBlank(ruleId)){
            return ApiResult.fail("ruleId不能为空");
        }
        crawlerRuleService.enableRule(ruleId,1);
        return ApiResult.ok("success");
    }


}
