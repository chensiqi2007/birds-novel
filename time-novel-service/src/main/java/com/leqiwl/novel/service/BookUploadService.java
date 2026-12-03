package com.leqiwl.novel.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.leqiwl.novel.config.WebMappingUrlConfig;
import com.leqiwl.novel.domain.dto.BookUploadInDto;
import com.leqiwl.novel.domain.entify.Chapter;
import com.leqiwl.novel.domain.entify.Content;
import com.leqiwl.novel.domain.entify.Novel;
import com.leqiwl.novel.domain.entify.NovelConver;
import com.leqiwl.novel.repository.ChapterRepository;
import com.leqiwl.novel.repository.ContentRepository;
import com.leqiwl.novel.repository.NovelConverRepository;
import com.leqiwl.novel.repository.NovelRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 后台手动上传整本书：写入小说、章节、正文与排行统计。
 */
@Slf4j
@Service
public class BookUploadService {

    /** 写入 novel.chapterList 的章节上限，避免单文档过大。 */
    private static final int INLINE_CHAPTER_LIMIT = 100;
    private static final Pattern SCRIPT_BLOCK =
            Pattern.compile("(?is)<script\\b[^>]*>.*?</script>");
    private static final Pattern IFRAME_BLOCK =
            Pattern.compile("(?is)<iframe\\b[^>]*>.*?</iframe>");

    @Resource
    private NovelRepository novelRepository;

    @Resource
    private ChapterRepository chapterRepository;

    @Resource
    private ContentRepository contentRepository;

    @Resource
    private NovelConverRepository novelConverRepository;

    public enum UploadStatus { OK, DUPLICATE }

    public static class UploadResult {
        public UploadStatus status;
        public String novelId;
        public int chapterCount;

        static UploadResult of(UploadStatus status, String novelId, int chapterCount) {
            UploadResult result = new UploadResult();
            result.status = status;
            result.novelId = novelId;
            result.chapterCount = chapterCount;
            return result;
        }
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = "novel#2m", allEntries = true),
            @CacheEvict(cacheNames = "novelById#2m", allEntries = true),
            @CacheEvict(cacheNames = "novelLast#1h", allEntries = true),
            @CacheEvict(cacheNames = "novelTypePage#1h", allEntries = true),
            @CacheEvict(cacheNames = "chapter#10m", allEntries = true),
            @CacheEvict(cacheNames = "novelConver#24h", allEntries = true)
    })
    public UploadResult upload(BookUploadInDto input) {
        String name = StrUtil.trim(input.getName());
        String idMark = "upload_" + SecureUtil.md5(name);
        if (novelRepository.getNovelByIdMark(idMark) != null) {
            return UploadResult.of(UploadStatus.DUPLICATE, null, 0);
        }

        Date now = new Date();
        String novelId = IdUtil.simpleUUID();
        String pageBase = pageBase();
        int totalChars = 0;
        List<Chapter> chapters = new ArrayList<>(input.getChapters().size());
        List<Content> contents = new ArrayList<>(input.getChapters().size());

        for (int i = 0; i < input.getChapters().size(); i++) {
            BookUploadInDto.ChapterInput chapterInput = input.getChapters().get(i);
            String chapterId = IdUtil.simpleUUID();
            String chapterName = StrUtil.trim(chapterInput.getChapterName());
            String contentText = sanitize(chapterInput.getContent());
            totalChars += contentText.replaceAll("<[^>]+>", "").length();

            Chapter chapter = new Chapter();
            chapter.setNovelId(novelId);
            chapter.setNovelName(name);
            chapter.setChapterId(chapterId);
            chapter.setChapterIndex(i + 1);
            chapter.setChapterName(chapterName);
            chapter.setChapterUrl(pageBase + "/" + novelId + "/" + chapterId + ".html");
            chapter.setPageUrl(pageBase + "/" + novelId + ".html");
            chapters.add(chapter);

            Content content = new Content();
            content.setNovelId(novelId);
            content.setNovelName(name);
            content.setChapterId(chapterId);
            content.setName(chapterName);
            content.setContentText(contentText);
            content.setRelUrl(chapter.getChapterUrl());
            contents.add(content);
        }

        Novel novel = new Novel();
        novel.setNovelId(novelId);
        novel.setIdMark(idMark);
        novel.setName(name);
        novel.setAuthor(StrUtil.trim(input.getAuthor()));
        novel.setNovelType(StrUtil.trim(input.getNovelType()));
        novel.setUpdateStatus(StrUtil.blankToDefault(StrUtil.trim(input.getUpdateStatus()), "连载"));
        novel.setWordNum(StrUtil.isNotBlank(input.getWordNum())
                ? StrUtil.trim(input.getWordNum())
                : String.format("%.2f", totalChars / 10000.0));
        novel.setScore(StrUtil.trim(input.getScore()));
        novel.setScorePersonNum(StrUtil.trim(input.getScorePersonNum()));
        novel.setKeywords(StrUtil.trim(input.getKeywords()));
        novel.setDescription(StrUtil.trim(input.getDescription()));
        novel.setIntro(StrUtil.trim(input.getIntro()));
        novel.setImage(StrUtil.trim(input.getImage()));
        novel.setChapterList(chapters.size() > INLINE_CHAPTER_LIMIT
                ? new ArrayList<>(chapters.subList(0, INLINE_CHAPTER_LIMIT))
                : new ArrayList<>(chapters));
        novel.setRelUrl(pageBase + "/" + novelId + ".html");
        novel.setCreateTime(now);
        novel.setUpdateTime(now);
        novel.setLastUpdateMark(now.getTime() + "");
        novel.setIsActive(1);

        novelRepository.save(novel);
        chapterRepository.saveAll(chapters);
        contentRepository.saveAll(contents);

        NovelConver conver = new NovelConver();
        conver.setNovelId(novelId);
        conver.setName(name);
        conver.setAuthor(novel.getAuthor());
        conver.setImage(novel.getImage());
        conver.setWordNum(novel.getWordNum());
        conver.setUpdateStatus(novel.getUpdateStatus());
        conver.setNovelType(novel.getNovelType());
        conver.setKeywords(novel.getKeywords());
        conver.setIntro(novel.getIntro());
        conver.setScore(novel.getScore());
        conver.setScorePersonNum(novel.getScorePersonNum());
        conver.setCreateTime(now);
        conver.setUpdateTime(now);
        conver.setIsActive(1);
        novelConverRepository.save(conver);

        log.info("上传书籍成功：{}，共 {} 章", name, chapters.size());
        return UploadResult.of(UploadStatus.OK, novelId, chapters.size());
    }

    /** 保留网页排版，仅移除脚本与内联框架，避免后台正文执行外部脚本。 */
    private String sanitize(String html) {
        String safe = html == null ? "" : html;
        safe = SCRIPT_BLOCK.matcher(safe).replaceAll("");
        safe = IFRAME_BLOCK.matcher(safe).replaceAll("");
        return safe.trim();
    }

    private String pageBase() {
        try {
            String page = WebMappingUrlConfig.instance().getPage();
            if (StrUtil.isNotBlank(page)) {
                return page;
            }
        } catch (Exception ignored) {
            log.debug("WebMappingUrlConfig 不可用，使用默认前台地址");
        }
        return "/web/page";
    }
}
