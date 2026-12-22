package com.example.xiaoyuanwaimai.payment.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.payment.dto.PayRequest;
import com.example.xiaoyuanwaimai.payment.service.PaymentService;
import com.example.xiaoyuanwaimai.payment.vo.PayResultVO;
import com.example.xiaoyuanwaimai.payment.vo.WalletVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生支付接口（M06，接口清单 44，FR-06-05 模拟支付）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）
 */
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
@RequireRole(RoleConstant.STUDENT)
public class PaymentController {

    private final PaymentService paymentService;

    /** 模拟支付：校验支付密码（123456）与余额充足 → 流转 + 支付流水 + 状态日志 */
    @PostMapping("/pay")
    public Result<PayResultVO> pay(@Valid @RequestBody PayRequest request) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(paymentService.pay(loginUser.getUserId(), request.getOrderNo(), request.getPayPassword()));
    }

    /** 模拟钱包查询（FR-06-05）：演示余额恒定充足 */
    @GetMapping("/wallet")
    public Result<WalletVO> wallet() {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(paymentService.getMockWallet(loginUser.getUserId()));
    }
}