package com.example.xiaoyuanwaimai.common.result;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页返回结构（接口设计文档 §1.4）：total / page / size / records
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResult<T> {

    /** 总记录数 */
    private Long total;

    /** 页码（从 1 开始） */
    private Integer page;

    /** 每页条数（默认 10，最大 100） */
    private Integer size;

    /** 当前页记录 */
    private List<T> records;
}