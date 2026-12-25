package com.example.xiaoyuanwaimai.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.xiaoyuanwaimai.common.constant.MemberCycleConstant;
import com.example.xiaoyuanwaimai.common.exception.BizException;
import com.example.xiaoyuanwaimai.common.result.ResultCode;
import com.example.xiaoyuanwaimai.user.entity.Membership;
import com.example.xiaoyuanwaimai.user.mapper.MembershipMapper;
import com.example.xiaoyuanwaimai.user.service.MemberService;
import com.example.xiaoyuanwaimai.user.vo.MemberVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 会员服务实现（B-10）
 * 续期规则：已有生效中记录则在原到期日基础上顺延；否则从当前时间起算
 */
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final MembershipMapper membershipMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberVO openMember(Long userId, String cycleType) {
        int days;
        if (MemberCycleConstant.MONTH.equals(cycleType)) {
            days = MemberCycleConstant.MONTH_DAYS;
        } else if (MemberCycleConstant.YEAR.equals(cycleType)) {
            days = MemberCycleConstant.YEAR_DAYS;
        } else {
            throw new BizException(ResultCode.MEMBER_CYCLE_INVALID);
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime base = now;
        Membership current = latestActive(userId);
        if (current != null && current.getEndTime().isAfter(now)) {
            // 已有未到期会员：从原到期日起顺延
            base = current.getEndTime();
        }
        LocalDateTime end = base.plusDays(days);

        // 历史记录统一置为失效，再落新记录保证唯一生效态
        membershipMapper.update(null, new LambdaUpdateWrapper<Membership>()
                .eq(Membership::getUserId, userId)
                .set(Membership::getStatus, 0));

        Membership record = new Membership();
        record.setUserId(userId);
        record.setCycleType(cycleType);
        record.setStartTime(now);
        record.setEndTime(end);
        record.setStatus(1);
        membershipMapper.insert(record);
        return toVO(record);
    }

    @Override
    @Transactional(readOnly = true)
    public MemberVO getMyMember(Long userId) {
        Membership current = latestActive(userId);
        if (current == null) {
            return MemberVO.builder().active(false).build();
        }
        return toVO(current);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActive(Long userId) {
        return latestActive(userId) != null;
    }

    /** 查询最新一条 status=1 记录（含已过期的，按 id 倒序取首条） */
    private Membership latestActive(Long userId) {
        return membershipMapper.selectOne(new LambdaQueryWrapper<Membership>()
                .eq(Membership::getUserId, userId)
                .eq(Membership::getStatus, 1)
                .orderByDesc(Membership::getId)
                .last("limit 1"), false);
    }

    private MemberVO toVO(Membership record) {
        return MemberVO.builder()
                .id(record.getId())
                .cycleType(record.getCycleType())
                .startTime(record.getStartTime())
                .endTime(record.getEndTime())
                .active(record.getEndTime().isAfter(LocalDateTime.now()))
                .build();
    }
}