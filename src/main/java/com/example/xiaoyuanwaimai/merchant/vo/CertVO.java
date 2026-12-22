package com.example.xiaoyuanwaimai.merchant.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 资质图片 VO（certType + url）
 */
@Data
@Builder
public class CertVO {

    /** LICENSE/FOOD_CERT */
    private String certType;

    private String url;
}