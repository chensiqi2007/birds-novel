package com.leqiwl.novel.admin.controller;

import com.leqiwl.novel.admin.config.AdminExceptionHandler;
import com.leqiwl.novel.domain.dto.NovelSetInDto;
import com.leqiwl.novel.domain.entify.Novel;
import com.leqiwl.novel.domain.entify.NovelSet;
import com.leqiwl.novel.domain.entify.SiteAnnouncement;
import com.leqiwl.novel.repository.NovelSetRepository;
import com.leqiwl.novel.repository.SiteAnnouncementRepository;
import com.leqiwl.novel.service.NovelService;
import com.leqiwl.novel.service.NovelSetService;
import com.leqiwl.novel.service.SiteAnnouncementService;
import org.junit.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

public class SiteContentTest {
    @Test
    public void announcementCanBePublishedAndUnpublishedWithoutLosingContent() throws Exception {
        SiteAnnouncementRepository repository = mock(SiteAnnouncementRepository.class);
        AtomicReference<SiteAnnouncement> stored = new AtomicReference<>();
        when(repository.findById("home")).thenAnswer(invocation -> Optional.ofNullable(stored.get()));
        when(repository.save(any(SiteAnnouncement.class))).thenAnswer(invocation -> {
            SiteAnnouncement announcement = invocation.getArgument(0);
            stored.set(announcement);
            return announcement;
        });
        SiteAnnouncementService service = new SiteAnnouncementService(repository);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new AnnouncementController(service))
                .setControllerAdvice(new AdminExceptionHandler()).build();

        assertNull(service.getPublished());
        mvc.perform(get("/announcement/view")).andExpect(view().name("view/site/announcement"))
                .andExpect(model().attributeExists("announcement"));
        mvc.perform(post("/announcement/save").contentType("application/json")
                .content("{\"title\":\" \",\"content\":\"Notice\",\"published\":true}"))
                .andExpect(jsonPath("$.success").value(false));
        assertNull(stored.get());

        mvc.perform(post("/announcement/save").contentType("application/json")
                .content("{\"title\":\" Updates \",\"content\":\" Notice \",\"published\":true}"))
                .andExpect(jsonPath("$.success").value(true));
        assertEquals("Updates", service.getPublished().getTitle());
        assertEquals("Notice", service.getPublished().getContent());

        mvc.perform(post("/announcement/save").contentType("application/json")
                .content("{\"title\":\"Updates\",\"content\":\"Notice\",\"published\":false}"))
                .andExpect(jsonPath("$.success").value(true));
        assertNull(service.getPublished());
        assertEquals("Notice", service.get().getContent());
    }

    @Test
    public void recommendationsSearchListAddAndRemoveThroughAdminEndpoints() throws Exception {
        NovelSetService sets = mock(NovelSetService.class);
        NovelService novels = mock(NovelService.class);
        Novel novel = new Novel();
        novel.setNovelId("sample");
        novel.setName("Sample book");
        NovelSet item = new NovelSet();
        item.setNovelId("sample");
        item.setName("Sample book");
        when(novels.getNovelByName(any())).thenReturn(new PageImpl<>(Collections.singletonList(novel)));
        when(sets.getPageBySetType(any())).thenReturn(new PageImpl<>(Collections.singletonList(item)));
        when(sets.saveByType("sample", "站长推荐"))
                .thenReturn(NovelSetService.AddResult.ADDED, NovelSetService.AddResult.ALREADY_ADDED);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new RecommendController(sets, novels)).build();

        mvc.perform(post("/recommend/getNovelByName").contentType("application/json")
                .content("{\"novelName\":\" Sample \"}"))
                .andExpect(jsonPath("$.data.data[0].novelId").value("sample"));
        verify(novels).getNovelByName(argThat(query -> "Sample".equals(query.getNovelName())));
        mvc.perform(post("/recommend/getByType").contentType("application/json")
                .content("{\"setType\":\"站长推荐\"}"))
                .andExpect(jsonPath("$.data.total").value(1));

        String book = "{\"novelId\":\"sample\",\"setType\":\"站长推荐\"}";
        mvc.perform(post("/recommend/set").contentType("application/json").content(book))
                .andExpect(jsonPath("$.success").value(true));
        mvc.perform(post("/recommend/set").contentType("application/json").content(book))
                .andExpect(jsonPath("$.success").value(false));
        mvc.perform(post("/recommend/remove").contentType("application/json").content(book))
                .andExpect(jsonPath("$.success").value(true));
        verify(sets).removeSet(argThat(query -> "sample".equals(query.getNovelId()) && "站长推荐".equals(query.getSetType())));
    }

    @Test
    public void changingRecommendationsInvalidatesTheHomepageCache() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            String type = "站长推荐";
            NovelSetRepository repository = mock(NovelSetRepository.class);
            NovelService novels = mock(NovelService.class);
            context.getBeanFactory().registerSingleton("novelSetRepository", repository);
            context.getBeanFactory().registerSingleton("novelService", novels);
            context.getBeanFactory().registerSingleton("mongoTemplate", mock(MongoTemplate.class));
            context.register(RecommendationCacheConfig.class);
            context.refresh();
            NovelSetService service = context.getBean(NovelSetService.class);
            Novel novel = new Novel();
            novel.setNovelId("sample");
            AtomicReference<NovelSet> stored = new AtomicReference<>();

            when(novels.getByNovelId("sample")).thenReturn(novel);
            when(repository.findBySetType(eq(type), any())).thenAnswer(invocation -> {
                NovelSet saved = stored.get();
                return saved == null ? Collections.emptyList() : Collections.singletonList(saved);
            });
            when(repository.existsByNovelIdAndSetType("sample", type)).thenAnswer(invocation -> stored.get() != null);
            when(repository.insert(any(NovelSet.class))).thenAnswer(invocation -> {
                NovelSet saved = invocation.getArgument(0);
                stored.set(saved);
                return saved;
            });
            doAnswer(invocation -> {
                stored.set(null);
                return null;
            }).when(repository).deleteBySetTypeAndNovelId(type, "sample");

            assertTrue(service.getBySetType(type).isEmpty());
            assertTrue(service.getBySetType(type).isEmpty());
            verify(repository, times(1)).findBySetType(eq(type), any());
            assertEquals(NovelSetService.AddResult.NOT_FOUND, service.saveByType("missing", type));
            assertEquals(NovelSetService.AddResult.ADDED, service.saveByType("sample", type));
            assertEquals("sample", service.getBySetType(type).get(0).getNovelId());
            assertEquals(NovelSetService.AddResult.ALREADY_ADDED, service.saveByType("sample", type));
            assertEquals(1, service.getBySetType(type).size());

            NovelSetInDto removal = new NovelSetInDto();
            removal.setNovelId("sample");
            removal.setSetType(type);
            service.removeSet(removal);
            assertTrue(service.getBySetType(type).isEmpty());
        }
    }

    @TestConfiguration
    @EnableCaching
    static class RecommendationCacheConfig {
        @Bean CacheManager cacheManager() { return new ConcurrentMapCacheManager(); }
        @Bean NovelSetService novelSetService() { return new NovelSetService(); }
    }
}
