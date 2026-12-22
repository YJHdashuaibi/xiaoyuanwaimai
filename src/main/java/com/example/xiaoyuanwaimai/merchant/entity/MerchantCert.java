package com.example.xiaoyuanwaimai.merchant.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家资质图片实体（数据库设计文档 §5.4 merchant_cert 表）
 */
@Data
@TableName("merchant_cert")
public class MerchantCert {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属申请 → merchant_apply.id */
    private Long applyId;

    /** 资质类型：LICENSE(营业执照)/FOOD_CERT(食品经营许可证) */
    private String certType;

    /** 图片保存路径（本地 /uploads 相对路径，D-14） */
    private String certUrl;

    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}