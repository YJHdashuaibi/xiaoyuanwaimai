package com.example.xiaoyuanwaimai.audit.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.xiaoyuanwaimai.audit.entity.AuditRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 审核记录映射器（D-10：审核记录永不删除，故实体无逻辑删除字段）
 */
@Mapper
public interface AuditRecordMapper extends BaseMapper<AuditRecord> {
}