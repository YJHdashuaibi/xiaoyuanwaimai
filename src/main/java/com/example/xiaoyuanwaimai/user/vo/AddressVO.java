package com.example.xiaoyuanwaimai.user.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 收货地址 VO（接口设计文档 §4.3）
 * receiverPhone 已脱敏（NFR-07）
 */
@Data
@Builder
public class AddressVO {

    private Long id;

    private String receiverName;

    private String receiverPhone;

    private String detail;

    /** 1=默认地址 0=非默认 */
    private Integer defaultFlag;
}