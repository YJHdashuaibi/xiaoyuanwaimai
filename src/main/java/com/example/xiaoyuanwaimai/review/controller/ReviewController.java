package com.example.xiaoyuanwaimai.review.controller;

import com.example.xiaoyuanwaimai.common.constant.RoleConstant;
import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.common.result.Result;
import com.example.xiaoyuanwaimai.review.dto.SubmitComplaintForm;
import com.example.xiaoyuanwaimai.review.dto.SubmitReviewForm;
import com.example.xiaoyuanwaimai.review.service.ComplaintService;
import com.example.xiaoyuanwaimai.review.service.ReviewService;
import com.example.xiaoyuanwaimai.review.vo.ComplaintSubmitVO;
import com.example.xiaoyuanwaimai.review.vo.MyComplaintVO;
import com.example.xiaoyuanwaimai.review.vo.ReviewSubmitVO;
import com.example.xiaoyuanwaimai.review.vo.ShopReviewListVO;
import com.example.xiaoyuanwaimai.security.annotation.RequireRole;
import com.example.xiaoyuanwaimai.security.context.LoginUser;
import com.example.xiaoyuanwaimai.security.context.LoginUserContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生评价投诉接口（M08，接口清单 54~57，FR-08-01~04）
 * 身份一律取自 LoginUserContext，禁止信任前端 userId（AC-10）；
 * GET /api/review/shop/{id} 为登录用户公开评价展示（FR-08-01 公开范围），其余学生本人数据隔离
 */
@RestController
@RequestMapping("/api/review")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    private final ComplaintService complaintService;

    /** 提交订单评价（接口清单 54，仅已完成订单，学生） */
    @PostMapping
    @RequireRole(RoleConstant.STUDENT)
    public Result<ReviewSubmitVO> submitReview(@Valid @RequestBody SubmitReviewForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(reviewService.submitReview(loginUser.getUserId(), form));
    }

    /** 商家评价列表（接口清单 55，登录用户，昵称脱敏 NFR-07） */
    @GetMapping("/shop/{id}")
    public Result<PageResult<ShopReviewListVO>> shopReviewPage(
            @PathVariable("id") Long shopId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        return Result.success(reviewService.pageShopReview(shopId, page, size));
    }

    /** 提交投诉（接口清单 56，学生，FR-08-02） */
    @PostMapping("/complaint")
    @RequireRole(RoleConstant.STUDENT)
    public Result<ComplaintSubmitVO> submitComplaint(@Valid @RequestBody SubmitComplaintForm form) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(complaintService.submitComplaint(loginUser.getUserId(), form));
    }

    /** 我的投诉列表（接口清单 57，学生本人，FR-08-04） */
    @GetMapping("/complaint/mine")
    @RequireRole(RoleConstant.STUDENT)
    public Result<PageResult<MyComplaintVO>> myComplaintPage(
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        LoginUser loginUser = LoginUserContext.require();
        return Result.success(complaintService.pageMine(loginUser.getUserId(), status, page, size));
    }
}