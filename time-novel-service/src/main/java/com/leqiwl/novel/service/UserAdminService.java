package com.leqiwl.novel.service;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import com.leqiwl.novel.domain.dto.UserInfoQueryInDto;
import com.leqiwl.novel.domain.entify.User;
import com.leqiwl.novel.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 后台用户管理：列表查询、启用停用、重置密码、注销账号。
 */
@Slf4j
@Service
public class UserAdminService {

    private static final int MAX_PAGE_SIZE = 100;

    @Resource
    private UserRepository userRepository;

    @Resource
    private MongoTemplate mongoTemplate;

    public Page<User> page(UserInfoQueryInDto query) {
        int pageNo = query.getPageNo() < 1 ? 1 : query.getPageNo();
        int pageSize = query.getPageSize() < 1 ? 10
                : Math.min(query.getPageSize(), MAX_PAGE_SIZE);

        List<Criteria> conditions = new ArrayList<>();
        //只查询未注销的账号
        conditions.add(Criteria.where("isActive").ne(0));
        String keyword = StrUtil.trim(query.getKeyword());
        if (StrUtil.isNotBlank(keyword)) {
            String pattern = Pattern.quote(keyword);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("userName").regex(pattern, "i"),
                    Criteria.where("viewName").regex(pattern, "i")));
        }
        if (null != query.getStatus()) {
            conditions.add(Criteria.where("status").is(query.getStatus()));
        }

        Query dbQuery = new Query();
        if (!conditions.isEmpty()) {
            dbQuery.addCriteria(new Criteria().andOperator(conditions.toArray(new Criteria[0])));
        }
        long total = mongoTemplate.count(dbQuery, User.class);

        dbQuery.with(org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Direction.DESC, "createTime"));
        dbQuery.skip((long) (pageNo - 1) * pageSize).limit(pageSize);
        List<User> users = mongoTemplate.find(dbQuery, User.class);
        return new PageImpl<>(users, PageRequest.of(pageNo - 1, pageSize), total);
    }

    public User get(String userId) {
        if (StrUtil.isBlank(userId)) {
            return null;
        }
        return userRepository.findById(userId)
                .filter(user -> user.getIsActive() != 0)
                .orElse(null);
    }

    public boolean updateStatus(String userId, int status) {
        User user = get(userId);
        if (null == user) {
            return false;
        }
        user.setStatus(status == 1 ? 1 : 0);
        user.setUpdateTime(new Date());
        userRepository.save(user);
        log.info("后台{}用户：{}", status == 1 ? "启用" : "禁用", user.getUserName());
        return true;
    }

    /**
     * 重置密码。传入空密码时随机生成，返回最终使用的明文密码供管理员转达。
     */
    public String resetPassword(String userId, String rawPassword) {
        User user = get(userId);
        if (null == user) {
            return null;
        }
        String password = StrUtil.isBlank(rawPassword)
                ? RandomUtil.randomString(8)
                : rawPassword.trim();
        user.setUserPassword(SecureUtil.md5(password));
        user.setUpdateTime(new Date());
        userRepository.save(user);
        log.info("后台重置用户密码：{}", user.getUserName());
        return password;
    }

    public boolean remove(String userId) {
        User user = get(userId);
        if (null == user) {
            return false;
        }
        user.setIsActive(0);
        user.setUpdateTime(new Date());
        userRepository.save(user);
        log.info("后台注销用户：{}", user.getUserName());
        return true;
    }
}
