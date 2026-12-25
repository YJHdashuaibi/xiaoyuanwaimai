package com.example.xiaoyuanwaimai.user.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import com.example.xiaoyuanwaimai.user.dto.OpenMemberForm;
import com.example.xiaoyuanwaimai.user.service.MemberService;
import com.example.xiaoyuanwaimai.user.vo.MemberVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 会员接口（B-10，仅学生）
 */
@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
@RequireRole(RoleConstant.STUDENT)
public class MemberController {

    private final MemberService memberService;

    /** 查询我的会员状态 */
    @GetMapping("/my")
    public Result<MemberVO> my() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(memberService.getMyMember(loginUser.getUserId()));
    }

    /** 开通/续期会员 */
    @PostMapping("/open")
    public Result<MemberVO> open(@Valid @RequestBody OpenMemberForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(memberService.openMember(loginUser.getUserId(), form.getCycleType()));
    }
}