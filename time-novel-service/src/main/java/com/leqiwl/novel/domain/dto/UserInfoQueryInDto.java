package com.leqiwl.novel.domain.dto;

import lombok.Data;

/**
 * 后台用户列表查询条件。
 */
@Data
public class UserInfoQueryInDto {

    /**
     * 页码，从 1 开始
     */
    private int pageNo = 1;

    private int pageSize = 10;

    /**
     * 账号或昵称关键字
     */
    private String keyword;

    /**
     * 状态筛选：1 正常，0 禁用；为空表示全部
     */
    private Integer status;
}
