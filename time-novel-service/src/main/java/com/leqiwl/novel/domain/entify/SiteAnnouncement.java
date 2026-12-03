package com.leqiwl.novel.domain.entify;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "siteAnnouncement")
public class SiteAnnouncement {
    @Id
    private String id;
    private String title;
    private String content;
    private boolean published;
}
