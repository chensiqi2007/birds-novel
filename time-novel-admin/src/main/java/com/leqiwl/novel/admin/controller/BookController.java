package com.leqiwl.novel.admin.controller;

import com.leqiwl.novel.common.base.ApiResult;
import com.leqiwl.novel.common.util.EntityToDtoUtil;
import com.leqiwl.novel.domain.dto.BookUploadInDto;
import com.leqiwl.novel.domain.dto.NovelInfoByNameInDto;
import com.leqiwl.novel.domain.dto.NovelInfoByNameOutDto;
import com.leqiwl.novel.domain.dto.NovelInfoOutDto;
import com.leqiwl.novel.domain.entify.Novel;
import com.leqiwl.novel.domain.entify.NovelType;
import com.leqiwl.novel.service.BookUploadService;
import com.leqiwl.novel.service.NovelService;
import com.leqiwl.novel.service.NovelTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author 飞鸟不过江
 * @description:
 * @date 2022/2/1 0001 15:03
 */
@Controller
@RequestMapping("/book")
public class BookController {


    @Autowired
    private NovelService novelService;

    @Autowired
    private NovelTypeService novelTypeService;

    @Autowired
    private BookUploadService bookUploadService;

    @GetMapping("queryView")
    public String query(){
        return "view/book/query";
    }

    @GetMapping("uploadView")
    public String uploadView(Model model){
        List<NovelType> novelTypes = novelTypeService.getNovelTypes();
        model.addAttribute("novelTypes", novelTypes);
        return "view/book/upload";
    }

    @PostMapping("/upload")
    @ResponseBody
    public ApiResult<?> upload(@RequestBody @Validated BookUploadInDto bookUploadInDto){
        BookUploadService.UploadResult result = bookUploadService.upload(bookUploadInDto);
        if (result.status == BookUploadService.UploadStatus.DUPLICATE) {
            return ApiResult.fail("已存在同名书籍，请修改书名或先删除原书");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("novelId", result.novelId);
        data.put("chapterCount", result.chapterCount);
        return ApiResult.ok(data);
    }

    @PostMapping("/queryByName")
    @ResponseBody
    public ApiResult<?> queryByName(@RequestBody NovelInfoByNameInDto novelInfoByNameInDto)
            throws InstantiationException, IllegalAccessException {
        Page<Novel> novelByName = novelService.getNovelByName(novelInfoByNameInDto);
        NovelInfoByNameOutDto novelInfoByNameOutDto = new NovelInfoByNameOutDto();
        novelInfoByNameOutDto.setTotal(novelByName.getTotalElements());
        novelInfoByNameOutDto.setData(
                EntityToDtoUtil.parseDataListWithUrl(novelByName.getContent(), NovelInfoOutDto.class)
        );
        return ApiResult.ok(novelInfoByNameOutDto);
    }


}
