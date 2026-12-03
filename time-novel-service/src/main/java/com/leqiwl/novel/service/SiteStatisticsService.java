package com.leqiwl.novel.service;

import com.leqiwl.novel.domain.entify.Chapter;
import com.leqiwl.novel.domain.entify.Content;
import com.leqiwl.novel.domain.entify.Novel;
import com.leqiwl.novel.domain.entify.NovelConver;
import com.leqiwl.novel.domain.entify.NovelSet;
import com.leqiwl.novel.domain.entify.NovelType;
import com.leqiwl.novel.domain.entify.User;
import com.leqiwl.novel.domain.entify.crawler.CrawlerRule;
import lombok.Data;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台数据统计与采集监控的数据来源，全部读取实时库数据。
 */
@Service
public class SiteStatisticsService {

    private static final int RECENT_LIMIT = 8;

    @Resource
    private MongoTemplate mongoTemplate;

    public DashboardStats dashboard() {
        DashboardStats stats = new DashboardStats();
        stats.setNovelCount(count(Novel.class));
        stats.setChapterCount(count(Chapter.class));
        stats.setContentCount(count(Content.class));
        stats.setUserCount(count(User.class));
        stats.setNovelTypeCount(count(NovelType.class));
        stats.setNovelSetCount(count(NovelSet.class));

        Query ruleQuery = new Query();
        long ruleCount = mongoTemplate.count(ruleQuery, CrawlerRule.class);
        long ruleOpenCount = mongoTemplate.count(
                new Query(Criteria.where("openStatus").is(1).and("isActive").is(1)), CrawlerRule.class);
        stats.setRuleCount(ruleCount);
        stats.setRuleOpenCount(ruleOpenCount);

        Date todayStart = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date weekStart = Date.from(LocalDate.now().minusDays(6).atStartOfDay(ZoneId.systemDefault()).toInstant());
        stats.setTodayNovelCount(mongoTemplate.count(
                new Query(Criteria.where("createTime").gte(todayStart)), Novel.class));
        stats.setWeekNovelCount(mongoTemplate.count(
                new Query(Criteria.where("createTime").gte(weekStart)), Novel.class));

        applyConverTotals(stats);
        stats.setTypeDistribution(typeDistribution());
        stats.setRecentNovels(recentNovels());
        stats.setHotNovels(hotNovels());
        return stats;
    }

    public MonitorStats monitor() {
        MonitorStats stats = new MonitorStats();
        stats.setNovelCount(count(Novel.class));
        stats.setChapterCount(count(Chapter.class));
        stats.setContentCount(count(Content.class));
        Date todayStart = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        stats.setTodayNovelCount(mongoTemplate.count(
                new Query(Criteria.where("createTime").gte(todayStart)), Novel.class));
        Date dayAgo = new Date(System.currentTimeMillis() - 24L * 60 * 60 * 1000);
        stats.setRecentChapterCount(mongoTemplate.count(
                new Query(Criteria.where("createTime").gte(dayAgo)), Chapter.class));

        Map<String, Long> novelsByRule = groupCount("novel", "ruleId");
        Map<String, Long> chaptersByRule = groupCount("chapter", "ruleId");
        List<RuleRow> rows = new ArrayList<>();
        List<CrawlerRule> rules = mongoTemplate.find(
                new Query(Criteria.where("isActive").is(1)).with(Sort.by(Sort.Direction.DESC, "updateTime")),
                CrawlerRule.class);
        for (CrawlerRule rule : rules) {
            RuleRow row = new RuleRow();
            row.setRuleId(rule.getRuleId());
            row.setRuleName(rule.getRuleName());
            row.setOpenStatus(rule.getOpenStatus());
            row.setInitStatus(rule.getInitStatus());
            row.setInitAfterInterval(rule.getInitAfterInterval());
            row.setUpdateTime(rule.getUpdateTime());
            if (rule.getListRule() != null) {
                row.setSourceUrl(rule.getListRule().getSourceUrl());
            }
            row.setNovelCount(novelsByRule.getOrDefault(rule.getRuleId(), 0L));
            row.setChapterCount(chaptersByRule.getOrDefault(rule.getRuleId(), 0L));
            rows.add(row);
        }
        stats.setRules(rows);
        stats.setRuleCount(rows.size());
        stats.setRuleOpenCount(rows.stream().filter(row -> row.getOpenStatus() == 1).count());
        return stats;
    }

    private void applyConverTotals(DashboardStats stats) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.group()
                        .sum("readNum").as("readNum")
                        .sum("clickNum").as("clickNum")
                        .sum("starNum").as("starNum"));
        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, "novelConver", Document.class);
        Document document = results.getUniqueMappedResult();
        if (document != null) {
            stats.setReadTotal(asLong(document.get("readNum")));
            stats.setClickTotal(asLong(document.get("clickNum")));
            stats.setStarTotal(asLong(document.get("starNum")));
        }
    }

    private List<TypeCount> typeDistribution() {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("novelType").nin(null, "")),
                Aggregation.group("novelType").count().as("count"),
                Aggregation.sort(Sort.Direction.DESC, "count"));
        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, "novel", Document.class);
        List<TypeCount> list = new ArrayList<>();
        for (Document document : results.getMappedResults()) {
            list.add(new TypeCount(String.valueOf(document.get("_id")), asLong(document.get("count"))));
        }
        return list;
    }

    private List<NovelBrief> recentNovels() {
        Query query = new Query().with(Sort.by(Sort.Direction.DESC, "updateTime")).limit(RECENT_LIMIT);
        return toBriefs(mongoTemplate.find(query, Novel.class));
    }

    private List<NovelBrief> hotNovels() {
        Query query = new Query().with(Sort.by(Sort.Direction.DESC, "clickNum")).limit(RECENT_LIMIT);
        List<NovelConver> convers = mongoTemplate.find(query, NovelConver.class);
        List<NovelBrief> briefs = new ArrayList<>();
        for (NovelConver conver : convers) {
            NovelBrief brief = new NovelBrief();
            brief.setNovelId(conver.getNovelId());
            brief.setName(conver.getName());
            brief.setAuthor(conver.getAuthor());
            brief.setNovelType(conver.getNovelType());
            brief.setUpdateStatus(conver.getUpdateStatus());
            brief.setWordNum(conver.getWordNum());
            brief.setClickNum(conver.getClickNum());
            brief.setReadNum(conver.getReadNum());
            briefs.add(brief);
        }
        return briefs;
    }

    private List<NovelBrief> toBriefs(List<Novel> novels) {
        List<NovelBrief> briefs = new ArrayList<>();
        for (Novel novel : novels) {
            NovelBrief brief = new NovelBrief();
            brief.setNovelId(novel.getNovelId());
            brief.setName(novel.getName());
            brief.setAuthor(novel.getAuthor());
            brief.setNovelType(novel.getNovelType());
            brief.setUpdateStatus(novel.getUpdateStatus());
            brief.setWordNum(novel.getWordNum());
            brief.setUpdateTime(novel.getUpdateTime());
            briefs.add(brief);
        }
        return briefs;
    }

    private Map<String, Long> groupCount(String collection, String field) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where(field).nin(null, "")),
                Aggregation.group(field).count().as("count"));
        AggregationResults<Document> results =
                mongoTemplate.aggregate(aggregation, collection, Document.class);
        Map<String, Long> counts = new HashMap<>();
        for (Document document : results.getMappedResults()) {
            counts.put(String.valueOf(document.get("_id")), asLong(document.get("count")));
        }
        return counts;
    }

    private long count(Class<?> entityClass) {
        return mongoTemplate.count(new Query(), entityClass);
    }

    private long asLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    @Data
    public static class DashboardStats {
        private long novelCount;
        private long chapterCount;
        private long contentCount;
        private long userCount;
        private long novelTypeCount;
        private long novelSetCount;
        private long ruleCount;
        private long ruleOpenCount;
        private long todayNovelCount;
        private long weekNovelCount;
        private long readTotal;
        private long clickTotal;
        private long starTotal;
        private List<TypeCount> typeDistribution = new ArrayList<>();
        private List<NovelBrief> recentNovels = new ArrayList<>();
        private List<NovelBrief> hotNovels = new ArrayList<>();
    }

    @Data
    public static class TypeCount {
        private String type;
        private long count;

        public TypeCount() {
        }

        public TypeCount(String type, long count) {
            this.type = type;
            this.count = count;
        }
    }

    @Data
    public static class NovelBrief {
        private String novelId;
        private String name;
        private String author;
        private String novelType;
        private String updateStatus;
        private String wordNum;
        private Long clickNum;
        private Long readNum;
        private Date updateTime;
    }

    @Data
    public static class MonitorStats {
        private long novelCount;
        private long chapterCount;
        private long contentCount;
        private long todayNovelCount;
        private long recentChapterCount;
        private long ruleCount;
        private long ruleOpenCount;
        private List<RuleRow> rules = new ArrayList<>();
    }

    @Data
    public static class RuleRow {
        private String ruleId;
        private String ruleName;
        private String sourceUrl;
        private int openStatus;
        private Integer initStatus;
        private long initAfterInterval;
        private Date updateTime;
        private long novelCount;
        private long chapterCount;
    }
}
