package com.example.xiaoyuanwaimai.review.service;

import com.example.xiaoyuanwaimai.common.result.PageResult;
import com.example.xiaoyuanwaimai.review.dto.HandleComplaintForm;
import com.example.xiaoyuanwaimai.review.dto.SubmitComplaintForm;
import com.example.xiaoyuanwaimai.review.vo.AdminComplaintListVO;
import com.example.xiaoyuanwaimai.review.vo.ComplaintHandleVO;
import com.example.xiaoyuanwaimai.review.vo.ComplaintSubmitVO;
import com.example.xiaoyuanwaimai.review.vo.MyComplaintVO;

/**
 * 投诉服务（M08/M09，接口清单 56~59，FR-08-02/03/04）
 */
public interface ComplaintService {

    /**
     * 提交投诉（学生，FR-08-02）：店铺存在校验（1201）、本人订单可选校验（1505）、编号 CP 规则唯一（uk_complaint_no）
     */
    ComplaintSubmitVO submitComplaint(Long userId, SubmitComplaintForm form);

    /**
     * 我的投诉列表（学生本人，可按 status 过滤，FR-08-04）
     */
    PageResult<MyComplaintVO> pageMine(Long userId, String status, int page, int size);

    /**
     * 投诉处理列表（管理员，默认 PENDING 未处理队列）
     */
    PageResult<AdminComplaintListVO> pageAdmin(String status, int page, int size);

    /**
     * 处理投诉（管理员）：仅 PENDING 可处理（1702 重复处理）；OFF_SHELF 下架店铺并记操作日志（NFR-08）
     */
    ComplaintHandleVO handle(Long adminUserId, Long complaintId, HandleComplaintForm form);
}