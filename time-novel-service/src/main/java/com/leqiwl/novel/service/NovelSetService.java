package com.leqiwl.novel.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.leqiwl.novel.domain.dto.NovelInfoBySetTypeInDto;
import com.leqiwl.novel.domain.dto.NovelSetInDto;
import com.leqiwl.novel.domain.entify.Novel;
import com.leqiwl.novel.domain.entify.NovelSet;
import com.leqiwl.novel.repository.NovelSetRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author: 飞鸟不过江
 * @Date: 2022/1/4 20:13
 * @Description:
 */
@Service
public class NovelSetService {

    private static final Sort RECOMMEND_ORDER = Sort.by(Sort.Direction.DESC, "createTime", "id");

    @Resource
    private NovelSetRepository novelSetRepository;

    @Resource
    private NovelService novelService;

    @Resource
    private MongoTemplate mongoTemplate;


    public enum AddResult { ADDED, ALREADY_ADDED, NOT_FOUND }

    @CacheEvict(cacheNames = "novelset#10m", key = "#p1")
    public AddResult saveByType(String novelId, String setType) {
        Novel novel = novelService.getByNovelId(novelId);
        if (novel == null || StrUtil.isBlank(novel.getNovelId())) return AddResult.NOT_FOUND;
        if (novelSetRepository.existsByNovelIdAndSetType(novelId, setType)) return AddResult.ALREADY_ADDED;
        NovelSet item = new NovelSet();
        BeanUtil.copyProperties(novel, item);
        item.setId(null);
        item.setSetType(setType);
        item.setCreateTime(new Date());
        try {
            novelSetRepository.insert(item);
            return AddResult.ADDED;
        } catch (DuplicateKeyException ignored) {
            return AddResult.ALREADY_ADDED;
        }
    }


    @Cacheable(cacheNames = "novelset#10m", key = "#p0")
    public List<NovelSet> getBySetType(String setType){
        List<NovelSet> novelSetList = novelSetRepository.findBySetType(setType, RECOMMEND_ORDER);
        if(CollectionUtil.isEmpty(novelSetList)){
            return new ArrayList<>();
        }
        return novelSetList;
    }


    public Page<NovelSet> getPageBySetType(NovelInfoBySetTypeInDto dto){
        Pageable pageable = PageRequest.of(dto.getPageNo(), dto.getPageSize(), RECOMMEND_ORDER);
        if(StrUtil.isBlank(dto.getSetType())){
            return  novelSetRepository.findAll(pageable);
        }
        return novelSetRepository.findAllBySetType(dto.getSetType(), pageable);
    }

    @CacheEvict(cacheNames = "novelset#10m", key = "#p0.setType")
    public void removeSet(NovelSetInDto dto){
        novelSetRepository.deleteBySetTypeAndNovelId(dto.getSetType(), dto.getNovelId());
    }



    public List<NovelSet> getByRandom(String setType){
        Aggregation agg = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("setType").is(setType)),
                Aggregation.sample(6)
        );
        AggregationResults<NovelSet> results = mongoTemplate.aggregate(agg, NovelSet.class, NovelSet.class);
        return results.getMappedResults();

    }


}
