package com.leqiwl.novel.admin.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.leqiwl.novel.common.base.ApiResult;
import com.leqiwl.novel.domain.dto.UserInfoQueryInDto;
import com.leqiwl.novel.domain.entify.Chapter;
import com.leqiwl.novel.domain.entify.CookieReadHis;
import com.leqiwl.novel.domain.entify.Novel;
import com.leqiwl.novel.domain.entify.User;
import com.leqiwl.novel.service.ChapterService;
import com.leqiwl.novel.service.NovelService;
import com.leqiwl.novel.service.UserAdminService;
import lombok.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 后台用户管理。
 *
 * @author 飞鸟不过江
 */
@Controller
@RequestMapping("/sysUser")
public class SysUserController {

    /**
     * 详情里最多展示的阅读历史条数
     */
    private static final int HIS_LIMIT = 20;

    @Resource
    private UserAdminService userAdminService;

    @Resource
    private NovelService novelService;

    @Resource
    private ChapterService chapterService;

    @GetMapping("/view")
    public String view() {
        return "view/system/user";
    }

    @PostMapping("/list")
    @ResponseBody
    public ApiResult<?> list(@RequestBody UserInfoQueryInDto query) {
        Page<User> page = userAdminService.page(query);
        List<UserRow> rows = page.getContent().stream()
                .map(UserRow::of)
                .collect(Collectors.toList());
        return ApiResult.ok(new UserPage(page.getNumber() + 1, page.getSize(),
                page.getTotalElements(), rows));
    }

    @PostMapping("/detail")
    @ResponseBody
    public ApiResult<?> detail(@RequestParam String userId) {
        User user = userAdminService.get(userId);
        if (null == user) {
            return ApiResult.fail("没有找到该用户");
        }

        List<BookRef> stars = new ArrayList<>();
        List<String> starIds = user.getStars();
        if (CollectionUtil.isNotEmpty(starIds)) {
            for (Novel novel : novelService.getNovelByNovelIds(starIds)) {
                stars.add(new BookRef(novel.getNovelId(), nameOf(novel.getName()),
                        StrUtil.blankToDefault(novel.getAuthor(), "未知作者")));
            }
        }

        List<HisRef> hisList = new ArrayList<>();
        List<CookieReadHis> his = user.getHis();
        if (CollectionUtil.isNotEmpty(his)) {
            List<CookieReadHis> limited = his.stream().limit(HIS_LIMIT).collect(Collectors.toList());
            List<String> novelIds = limited.stream()
                    .map(CookieReadHis::getNovelId)
                    .filter(StrUtil::isNotBlank)
                    .distinct()
                    .collect(Collectors.toList());
            Map<String, String> novelNames = new HashMap<>();
            for (Novel novel : novelService.getNovelByNovelIds(novelIds)) {
                novelNames.put(novel.getNovelId(), nameOf(novel.getName()));
            }
            for (CookieReadHis item : limited) {
                Chapter chapter = StrUtil.isBlank(item.getChapterId())
                        ? null : chapterService.getByChapterId(item.getChapterId());
                hisList.add(new HisRef(item.getNovelId(),
                        novelNames.getOrDefault(item.getNovelId(), "未知书籍"),
                        item.getChapterId(),
                        chapter == null ? "" : StrUtil.blankToDefault(chapter.getChapterName(), "")));
            }
        }

        return ApiResult.ok(new UserDetail(UserRow.of(user), stars, hisList));
    }

    @PostMapping("/updateStatus")
    @ResponseBody
    public ApiResult<?> updateStatus(@RequestParam String userId, @RequestParam int status) {
        if (StrUtil.isBlank(userId)) {
            return ApiResult.fail("缺少用户标识");
        }
        if (!userAdminService.updateStatus(userId, status)) {
            return ApiResult.fail("没有找到该用户");
        }
        return ApiResult.ok(status == 1 ? "已启用该账号" : "已禁用该账号");
    }

    @PostMapping("/resetPassword")
    @ResponseBody
    public ApiResult<?> resetPassword(@RequestParam String userId,
                                     @RequestParam(required = false) String password) {
        if (StrUtil.isBlank(userId)) {
            return ApiResult.fail("缺少用户标识");
        }
        String finalPassword = userAdminService.resetPassword(userId, password);
        if (null == finalPassword) {
            return ApiResult.fail("没有找到该用户");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("password", finalPassword);
        return ApiResult.ok(data);
    }

    @PostMapping("/remove")
    @ResponseBody
    public ApiResult<?> remove(@RequestParam String userId) {
        if (StrUtil.isBlank(userId)) {
            return ApiResult.fail("缺少用户标识");
        }
        if (!userAdminService.remove(userId)) {
            return ApiResult.fail("没有找到该用户");
        }
        return ApiResult.ok("已注销该账号，相关数据保留");
    }

    private String nameOf(String name) {
        return StrUtil.blankToDefault(name, "未命名");
    }

    @Value
    public static class UserRow {
        String id;
        String userName;
        String viewName;
        int status;
        int starCount;
        int hisCount;
        Date createTime;
        Date updateTime;

        static UserRow of(User user) {
            return new UserRow(user.getId(), user.getUserName(), user.getViewName(),
                    user.getStatus(),
                    user.getStars() == null ? 0 : user.getStars().size(),
                    user.getHis() == null ? 0 : user.getHis().size(),
                    user.getCreateTime(), user.getUpdateTime());
        }
    }

    @Value
    public static class BookRef {
        String novelId;
        String name;
        String author;
    }

    @Value
    public static class HisRef {
        String novelId;
        String novelName;
        String chapterId;
        String chapterName;
    }

    @Value
    public static class UserDetail {
        UserRow user;
        List<BookRef> stars;
        List<HisRef> his;
    }

    @Value
    public static class UserPage {
        int pageNo;
        int pageSize;
        long total;
        List<UserRow> data;
    }
}
