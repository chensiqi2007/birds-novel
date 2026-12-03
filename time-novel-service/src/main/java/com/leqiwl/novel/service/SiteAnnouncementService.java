package com.leqiwl.novel.service;

import cn.hutool.core.util.StrUtil;
import com.leqiwl.novel.domain.entify.SiteAnnouncement;
import com.leqiwl.novel.repository.SiteAnnouncementRepository;
import org.springframework.stereotype.Service;

@Service
public class SiteAnnouncementService {
    private static final String HOME_ID = "home";
    private final SiteAnnouncementRepository repository;

    public SiteAnnouncementService(SiteAnnouncementRepository repository) {
        this.repository = repository;
    }

    public SiteAnnouncement get() {
        return repository.findById(HOME_ID).orElseGet(SiteAnnouncement::new);
    }

    public SiteAnnouncement getPublished() {
        return repository.findById(HOME_ID).filter(SiteAnnouncement::isPublished).orElse(null);
    }

    public void save(String title, String content, boolean published) {
        SiteAnnouncement announcement = new SiteAnnouncement();
        announcement.setId(HOME_ID);
        announcement.setTitle(StrUtil.trim(title));
        announcement.setContent(StrUtil.trim(content));
        announcement.setPublished(published);
        repository.save(announcement);
    }
}
