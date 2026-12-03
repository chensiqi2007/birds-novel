package com.leqiwl.novel.admin.controller;

import cn.hutool.core.util.StrUtil;
import com.leqiwl.novel.common.base.ApiResult;
import com.leqiwl.novel.service.SiteAnnouncementService;
import lombok.Data;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Controller
@RequestMapping("/announcement")
public class AnnouncementController {
    private final SiteAnnouncementService announcements;

    public AnnouncementController(SiteAnnouncementService announcements) {
        this.announcements = announcements;
    }

    @GetMapping("/view")
    public String view(Model model) {
        model.addAttribute("announcement", announcements.get());
        return "view/site/announcement";
    }

    @PostMapping("/save")
    @ResponseBody
    public ApiResult<?> save(@Valid @RequestBody AnnouncementInput input) {
        if (StrUtil.hasBlank(input.getTitle(), input.getContent())) {
            return ApiResult.fail("请填写标题和正文");
        }
        announcements.save(input.getTitle(), input.getContent(), input.isPublished());
        return ApiResult.ok(input.isPublished() ? "公告已发布" : "公告已保存，前台不显示");
    }

    @Data
    public static class AnnouncementInput {
        @NotBlank(message = "请填写标题")
        @Size(max = 60, message = "标题最多 60 个字符")
        private String title;
        @NotBlank(message = "请填写正文")
        @Size(max = 1000, message = "正文最多 1000 个字符")
        private String content;
        private boolean published;
    }
}
