package com.leqiwl.novel.admin.controller;

import com.leqiwl.novel.common.base.ApiResult;
import com.leqiwl.novel.domain.dto.NovelInfoByNameInDto;
import com.leqiwl.novel.domain.dto.NovelInfoBySetTypeInDto;
import com.leqiwl.novel.domain.dto.NovelSetInDto;
import com.leqiwl.novel.enums.NovelSetTypeEnum;
import com.leqiwl.novel.service.NovelService;
import com.leqiwl.novel.service.NovelSetService;
import lombok.Value;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author: 飞鸟不过江
 * @Date: 2022/1/28 19:29
 * @Description:
 */
@Controller
@RequestMapping("/recommend")
public class RecommendController {

    private final NovelSetService novelSetService;
    private final NovelService novelService;

    public RecommendController(NovelSetService novelSetService, NovelService novelService) {
        this.novelSetService = novelSetService;
        this.novelService = novelService;
    }

    @GetMapping("/view")
    public String recommendView(){
        return "view/book/recommend";
    }


    @PostMapping("/set")
    @ResponseBody
    public ApiResult<?> set(@RequestBody @Validated NovelSetInDto novelSetInDto){
        if (!validType(novelSetInDto.getSetType())) return ApiResult.fail("请选择有效的推荐类型");
        switch (novelSetService.saveByType(novelSetInDto.getNovelId(), novelSetInDto.getSetType())) {
            case NOT_FOUND: return ApiResult.fail("没有找到这本书，请重新搜索");
            case ALREADY_ADDED: return ApiResult.fail("这本书已在当前推荐列表中");
            default: return ApiResult.ok("已添加推荐");
        }
    }

    @PostMapping("/getByType")
    @ResponseBody
    public ApiResult<BookPage> getByType(@RequestBody NovelInfoBySetTypeInDto query) {
        if (!validPageSize(query.getPageSize())) return ApiResult.fail("每页条数须为 1 至 50");
        if (query.getSetType() != null && !query.getSetType().isEmpty() && !validType(query.getSetType())) {
            return ApiResult.fail("请选择有效的推荐类型");
        }
        Page<BookSummary> page = novelSetService.getPageBySetType(query).map(book ->
                new BookSummary(book.getNovelId(), book.getName(), book.getAuthor(), book.getNovelType(), book.getSetType()));
        return ApiResult.ok(new BookPage(page.getNumber() + 1, page.getSize(), page.getTotalElements(), page.getContent()));
    }


    @PostMapping("/getNovelByName")
    @ResponseBody
    public ApiResult<BookPage> getNovelByName(@RequestBody @Validated NovelInfoByNameInDto query) {
        if (!validPageSize(query.getPageSize())) return ApiResult.fail("每页条数须为 1 至 50");
        String keyword = query.getNovelName().trim();
        if (keyword.isEmpty() || keyword.length() > 100) return ApiResult.fail("请输入 1 至 100 个字符的书名");
        query.setNovelName(keyword);
        Page<BookSummary> page = novelService.getNovelByName(query).map(book ->
                new BookSummary(book.getNovelId(), book.getName(), book.getAuthor(), book.getNovelType(), null));
        return ApiResult.ok(new BookPage(page.getNumber() + 1, page.getSize(), page.getTotalElements(), page.getContent()));
    }



    @PostMapping("/remove")
    @ResponseBody
    public ApiResult<?> remove(@RequestBody @Validated NovelSetInDto novelSetInDto){
        if (!validType(novelSetInDto.getSetType())) return ApiResult.fail("请选择有效的推荐类型");
        novelSetService.removeSet(novelSetInDto);
        return ApiResult.ok("已移除推荐");
    }

    private static boolean validType(String type) {
        return NovelSetTypeEnum.ZZ.getName().equals(type) || NovelSetTypeEnum.SH.getName().equals(type);
    }

    private static boolean validPageSize(int size) {
        return size >= 1 && size <= 50;
    }

    @Value
    public static class BookSummary {
        String novelId;
        String name;
        String author;
        String novelType;
        String setType;
    }

    @Value
    public static class BookPage {
        int pageNo;
        int pageSize;
        long total;
        List<BookSummary> data;
    }
}
