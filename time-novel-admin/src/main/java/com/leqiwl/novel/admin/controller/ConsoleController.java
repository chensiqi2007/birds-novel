package com.leqiwl.novel.admin.controller;

import com.leqiwl.novel.common.base.ApiResult;
import com.leqiwl.novel.service.SiteStatisticsService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;

/**
 * @author: 飞鸟不过江
 * @Date: 2022/1/28 17:47
 * @Description:
 */
@Controller
@RequestMapping("/console")
public class ConsoleController {

    @Resource
    private SiteStatisticsService siteStatisticsService;

    @GetMapping("")
    public String console(){
        return "view/console/console";
    }

    @PostMapping("/statistics")
    @ResponseBody
    public ApiResult<?> statistics(){
        return ApiResult.ok(siteStatisticsService.dashboard());
    }


    @GetMapping("dataStatistics")
    public String dataStatistics(){
        return "view/console/dataStatistics";
    }

    @GetMapping("dataAnalysis")
    public String dataAnalysis(){
        return "view/console/dataAnalysis";
    }



}
