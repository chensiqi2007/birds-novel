package com.leqiwl.novel.repository;

import com.leqiwl.novel.domain.entify.SiteAnnouncement;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SiteAnnouncementRepository extends MongoRepository<SiteAnnouncement, String> {
}
