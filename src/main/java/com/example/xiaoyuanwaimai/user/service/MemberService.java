package com.example.xiaoyuanwaimai.user.service;

import com.example.xiaoyuanwaimai.user.vo.MemberVO;

/**
 * 会员服务（B-10）
 */
public interface MemberService {

    /** 开通/续期会员 */
    MemberVO openMember(Long userId, String cycleType);

    /** 查询当前会员状态（无记录返回 active=false，不抛错） */
    MemberVO getMyMember(Long userId);

    /** 校验用户当前是否为有效会员 */
    boolean isActive(Long userId);
}