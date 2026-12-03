package com.leqiwl.novel.domain.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

/**
 * 后台手动上传书籍入参。章节正文支持 HTML，前台按网页排版渲染。
 */
@Data
public class BookUploadInDto {

    @NotBlank(message = "请填写书名")
    @Size(max = 100, message = "书名最多 100 个字符")
    private String name;

    @Size(max = 60, message = "作者最多 60 个字符")
    private String author;

    @Size(max = 40, message = "分类最多 40 个字符")
    private String novelType;

    @Size(max = 20, message = "状态最多 20 个字符")
    private String updateStatus;

    @Size(max = 20, message = "字数最多 20 个字符")
    private String wordNum;

    @Size(max = 20, message = "评分最多 20 个字符")
    private String score;

    @Size(max = 20, message = "评分人数最多 20 个字符")
    private String scorePersonNum;

    @Size(max = 200, message = "关键词最多 200 个字符")
    private String keywords;

    @Size(max = 300, message = "描述最多 300 个字符")
    private String description;

    @Size(max = 5000, message = "简介最多 5000 个字符")
    private String intro;

    @Size(max = 500, message = "封面地址最多 500 个字符")
    private String image;

    @Valid
    @NotEmpty(message = "请至少添加一个章节")
    private List<ChapterInput> chapters = new ArrayList<>();

    @Data
    public static class ChapterInput {

        @NotBlank(message = "请填写章节名称")
        @Size(max = 200, message = "章节名称最多 200 个字符")
        private String chapterName;

        @NotBlank(message = "请填写章节正文")
        @Size(max = 500000, message = "单个章节正文过长")
        private String content;
    }
}
