-- =====================================================================
-- 校园外卖点餐平台 xiaoyuanwaimai 数据库初始化脚本
-- 依据：《数据库设计文档》V1.0
-- 约定：utf8mb4 / InnoDB / 金额 BIGINT(分) / 逻辑删除 deleted / 无物理外键
-- 说明：张表按文档 §5 数据字典 + §6 索引约束实现，字段名与类型一一对应。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS `xiaoyuanwaimai`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE `xiaoyuanwaimai`;

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 5.1 user 用户表（M01）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `phone`       VARCHAR(20)  NOT NULL COMMENT '手机号（登录账号），唯一',
    `password`    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文（NFR-04），不回传',
    `nickname`    VARCHAR(50)  NOT NULL COMMENT '昵称',
    `avatar`      VARCHAR(255) NULL COMMENT '头像 URL',
    `role`        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/MERCHANT/ADMIN',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=正常 0=封禁（FR-09-02）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除 0=有效 1=已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_phone` (`phone`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '用户表';

-- ---------------------------------------------------------------------
-- 5.2 user_address 收货地址表（M01/M06）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `user_address`;
CREATE TABLE `user_address` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       BIGINT       NOT NULL COMMENT '所属用户 → user.id',
    `receiver_name` VARCHAR(30)  NOT NULL COMMENT '收货人姓名',
    `receiver_phone` VARCHAR(20) NOT NULL COMMENT '收货电话',
    `detail`        VARCHAR(200) NOT NULL COMMENT '收货地址详情（宿舍楼/楼栋房间等）',
    `default_flag`  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认地址：1=是 0=否（同用户仅一个默认，对应接口 defaultFlag）',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_user_address_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '收货地址表';

-- ---------------------------------------------------------------------
-- 5.3 merchant_apply 商家入驻申请表（M02）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `merchant_apply`;
CREATE TABLE `merchant_apply` (
    `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `apply_no`        VARCHAR(32)  NOT NULL COMMENT '申请编号（唯一，幂等）',
    `merchant_user_id` BIGINT      NOT NULL COMMENT '商家账号 → user.id',
    `shop_name`       VARCHAR(50)  NOT NULL COMMENT '申请店铺名称',
    `shop_address`    VARCHAR(200) NOT NULL COMMENT '营业地址（校园周边）',
    `shop_category`   VARCHAR(30)  NOT NULL COMMENT '分类枚举：FAST_FOOD(快餐)/DRINK(奶茶)/MEAL(简餐)/FRUIT(水果)/OTHER(其他)',
    `contact_name`    VARCHAR(30)  NOT NULL COMMENT '联系人',
    `contact_phone`   VARCHAR(20)  NOT NULL COMMENT '联系电话',
    `description`     VARCHAR(500) NULL COMMENT '店铺简介',
    `audit_status`    VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
    `reject_reason`   VARCHAR(255) NULL COMMENT '驳回原因（REJECTED 时必填）',
    `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`         TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_merchant_apply_apply_no` (`apply_no`),
    KEY `idx_merchant_apply_user_id` (`merchant_user_id`),
    KEY `idx_merchant_apply_status` (`audit_status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商家入驻申请表';

-- ---------------------------------------------------------------------
-- 5.4 merchant_cert 商家资质图片表（M02）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `merchant_cert`;
CREATE TABLE `merchant_cert` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `apply_id`    BIGINT       NOT NULL COMMENT '所属申请 → merchant_apply.id',
    `cert_type`   VARCHAR(30)  NOT NULL COMMENT '资质类型：LICENSE(营业执照)/FOOD_CERT(食品经营许可证)',
    `cert_url`    VARCHAR(255) NOT NULL COMMENT '图片保存路径（本地 /uploads 相对路径，D-14）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_merchant_cert_apply_id` (`apply_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商家资质图片表';

-- ---------------------------------------------------------------------
-- 5.5 audit_record 审核记录表（M02/M09）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `audit_record`;
CREATE TABLE `audit_record` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `target_type` VARCHAR(30)  NOT NULL COMMENT '审核对象类型：SHOP_APPLY(入驻)/SHOP_INFO(店铺资质变更)',
    `target_id`   BIGINT       NOT NULL COMMENT '对应目标主键 id',
    `operator_id` BIGINT       NOT NULL COMMENT '审核管理员 → user.id',
    `action`      VARCHAR(20)  NOT NULL COMMENT '审核动作：APPROVE/REJECT',
    `remark`      VARCHAR(255) NULL COMMENT '备注/驳回理由',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '审核时间',
    PRIMARY KEY (`id`),
    KEY `idx_audit_record_target` (`target_type`, `target_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '审核记录表';

-- ---------------------------------------------------------------------
-- 5.6 shop 店铺（商户主体）表（M03，核心审核对象）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `shop`;
CREATE TABLE `shop` (
    `id`                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `merchant_user_id`       BIGINT       NOT NULL COMMENT '经营者账号 → user.id，一个商家一张店（D-04）',
    `name`                   VARCHAR(50)  NOT NULL COMMENT '店铺名称',
    `logo`                   VARCHAR(255) NULL COMMENT '店铺招牌图',
    `description`            VARCHAR(500) NULL COMMENT '店铺简介（FR-03-01）',
    `category`               VARCHAR(30)  NOT NULL COMMENT '店铺分类枚举：FAST_FOOD/DRINK/MEAL/FRUIT/OTHER',
    `address`                VARCHAR(200) NOT NULL COMMENT '营业地址',
    `contact_phone`          VARCHAR(20)  NOT NULL COMMENT '店铺联系电话',
    `min_price`              BIGINT       NOT NULL DEFAULT 0 COMMENT '起送价（分，FR-03-01，下单校验 FR-06-03）',
    `delivery_fee`           BIGINT       NOT NULL DEFAULT 0 COMMENT '配送费（分）',
    `delivery_range`         VARCHAR(200) NULL COMMENT '配送范围说明',
    `notices`                VARCHAR(200) NULL COMMENT '店铺公告（FR-05-05 详情展示）',
    `estimated_delivery_min` INT          NOT NULL DEFAULT 30 COMMENT '预计送达时长（分钟，FR-05-01 卡片展示/FR-07-03 预估），商家可配置默认 30',
    `license_url`            VARCHAR(255) NULL COMMENT '当前生效营业执照 URL（审核通过后对外展示，FR-05-05）',
    `food_cert_url`          VARCHAR(255) NULL COMMENT '当前生效食品经营许可证 URL（审核通过后对外展示，FR-05-05）',
    `pending_license_url`    VARCHAR(255) NULL COMMENT '待复核新营业执照 URL（资质变更暂存，FR-02-05，审核通过前不对外）',
    `pending_food_cert_url`  VARCHAR(255) NULL COMMENT '待复核新许可证 URL（资质变更暂存，FR-02-05）',
    `pending_remark`         VARCHAR(500) NULL COMMENT '资质变更说明文字（商家提交时填写）',
    `pending_attach`         VARCHAR(2000) NULL COMMENT '资质变更附件文件 JSON 数组：[{"name":"xx.pdf","url":"/uploads/..."}]',
    `business_status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '营业开关（商家可改）：1=营业中 0=休息中（FR-03-02）',
    `audit_status`           VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED/PENDING_REVIEW（D-11，GO-06；资质变更时置 PENDING_REVIEW）',
    `open_time`              TIME         NULL COMMENT '每日开始营业时间（可空=全天）',
    `close_time`             TIME         NULL COMMENT '每日停止营业时间',
    `month_sales`            INT          NOT NULL DEFAULT 0 COMMENT '月售聚合（冗余，FR-05-01 展示）',
    `overall_rating`         DECIMAL(2,1) NOT NULL DEFAULT 5.0 COMMENT '平均评分（冗余聚合，FR-08-01）',
    `status`                 TINYINT      NOT NULL DEFAULT 1 COMMENT '平台管控（管理员）：1=启用 0=停用/下架（FR-09-01）',
    `create_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`            DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`                TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_shop_merchant_user` (`merchant_user_id`),
    KEY `idx_shop_audit` (`audit_status`, `status`, `business_status`),
    KEY `idx_shop_zone` (`zone`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '店铺（商户主体）表';

-- ---------------------------------------------------------------------
-- 5.7 menu_category 菜品分类表（M04）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `menu_category`;
CREATE TABLE `menu_category` (
    `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `shop_id`     BIGINT      NOT NULL COMMENT '所属店铺 → shop.id',
    `name`        VARCHAR(30) NOT NULL COMMENT '分类名（如"招牌主食"）',
    `sort_order`  INT         NOT NULL DEFAULT 0 COMMENT '排序权重，值小在前（FR-04-01）',
    `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_menu_category_shop` (`shop_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '菜品分类表';

-- ---------------------------------------------------------------------
-- 5.8 dish 菜品表（M04）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `dish`;
CREATE TABLE `dish` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `shop_id`     BIGINT       NOT NULL COMMENT '所属店铺 → shop.id',
    `category_id` BIGINT       NULL COMMENT '所属分类 → menu_category.id（可空=未分类）',
    `name`        VARCHAR(50)  NOT NULL COMMENT '菜品名称（FR-04-02）',
    `image`       VARCHAR(255) NULL COMMENT '菜品图片',
    `price`       BIGINT       NOT NULL COMMENT '单价（分，FR-04-02）',
    `description` VARCHAR(300) NULL COMMENT '菜品描述',
    `tag`         VARCHAR(30)  NULL COMMENT '口味标签（如"微辣/不辣"）',
    `stock`       INT          NULL COMMENT '限购/库存（NULL=不限，FR-04-05 预留）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=上架 0=下架（FR-04-04）',
    `month_sales` INT          NOT NULL DEFAULT 0 COMMENT '月售（冗余聚合）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_dish_shop` (`shop_id`, `status`),
    KEY `idx_dish_category` (`category_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '菜品表';

-- ---------------------------------------------------------------------
-- 5.9 cart_item 购物车表（M06）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `cart_item`;
CREATE TABLE `cart_item` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT       NOT NULL COMMENT '用户 → user.id',
    `shop_id`     BIGINT       NOT NULL COMMENT '店铺 → shop.id（同一用户跨店购物车按店分组）',
    `dish_id`     BIGINT       NOT NULL COMMENT '菜品 → dish.id',
    `dish_name`   VARCHAR(50)  NOT NULL COMMENT '菜品名（冗余展示快照）',
    `dish_image`  VARCHAR(255) NULL COMMENT '图片（冗余）',
    `dish_price`  BIGINT       NOT NULL COMMENT '加入时单价（分，冗余，下单时重新核价）',
    `quantity`    INT          NOT NULL DEFAULT 1 COMMENT '数量',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cart_user_dish` (`user_id`, `dish_id`),
    KEY `idx_cart_user_shop` (`user_id`, `shop_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '购物车表';

-- ---------------------------------------------------------------------
-- 5.10 orders 订单表（M06/M07）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders` (
    `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_no`         VARCHAR(32)  NOT NULL COMMENT '订单号（业务单号，幂等键，FR-07-01）',
    `user_id`          BIGINT       NOT NULL COMMENT '下单用户 → user.id',
    `shop_id`          BIGINT       NOT NULL COMMENT '店铺 → shop.id',
    `receiver_name`    VARCHAR(30)  NOT NULL COMMENT '收货人（快照，取用户地址）',
    `receiver_phone`   VARCHAR(20)  NOT NULL COMMENT '收货电话（快照）',
    `receiver_address` VARCHAR(200) NOT NULL COMMENT '配送地址（快照）',
    `remark`           VARCHAR(200) NULL COMMENT '订单备注（如"不要辣"）',
    `delivery_type`    VARCHAR(20)  NOT NULL DEFAULT 'SELF_DELIVERY' COMMENT 'SELF_DELIVERY(商家自送)/SELF_PICKUP(自取)（FR-07-03）',
    `dish_amount`      BIGINT       NOT NULL COMMENT '菜品小计（分 = Σ明细 subtotal）',
    `delivery_fee`     BIGINT       NOT NULL DEFAULT 0 COMMENT '配送费（分）',
    `coupon_id`        BIGINT       NULL COMMENT '使用的优惠券 → coupon.id（无券为 NULL）',
    `coupon_name`      VARCHAR(50)  NULL COMMENT '优惠券名称快照（FR-06-03 快照原则）',
    `coupon_discount`  BIGINT       NOT NULL DEFAULT 0 COMMENT '优惠金额（分），即满减减免额',
    `total_amount`     BIGINT       NOT NULL COMMENT '实付总额（分 = dish_amount + delivery_fee - coupon_discount）',
    `status`           VARCHAR(30)  NOT NULL DEFAULT 'PENDING_PAYMENT' COMMENT '状态机六态，见文档',
    `version`          INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本（D-08，防并发流转）',
    `pay_time`         DATETIME     NULL COMMENT '支付成功时间',
    `accept_time`      DATETIME     NULL COMMENT '商家接单时间（冗余展示/AI时间线）',
    `estimated_time`   DATETIME     NULL COMMENT '预计送达/可取时间',
    `cancel_reason`    VARCHAR(255) NULL COMMENT '取消原因/超时取消标记',
    `create_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_orders_order_no` (`order_no`),
    KEY `idx_orders_user` (`user_id`, `status`),
    KEY `idx_orders_shop` (`shop_id`, `status`),
    KEY `idx_orders_create` (`create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订单表';

-- ---------------------------------------------------------------------
-- 5.11 order_item 订单明细快照表（M07）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_id`    BIGINT       NOT NULL COMMENT '所属订单 → orders.id',
    `dish_id`     BIGINT       NULL COMMENT '原菜品 id（可空：菜品删除后仍保留快照）',
    `dish_name`   VARCHAR(50)  NOT NULL COMMENT '下单时菜品名称（快照，D-07）',
    `dish_image`  VARCHAR(255) NULL COMMENT '图片快照',
    `dish_price`  BIGINT       NOT NULL COMMENT '下单时单价（分，快照）',
    `quantity`    INT          NOT NULL DEFAULT 1 COMMENT '数量',
    `subtotal`    BIGINT       NOT NULL COMMENT '小计（分 = dish_price × quantity）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_order_item_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订单明细快照表';

-- ---------------------------------------------------------------------
-- 5.12 order_status_log 订单状态日志表（M07）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `order_status_log`;
CREATE TABLE `order_status_log` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_id`      BIGINT       NOT NULL COMMENT '订单 → orders.id',
    `from_status`   VARCHAR(30)  NULL COMMENT '变更前状态（首条为 NULL-PENDING_PAYMENT）',
    `to_status`     VARCHAR(30)  NOT NULL COMMENT '变更后状态',
    `action`        VARCHAR(30)  NOT NULL COMMENT '触发动作：CREATE(下单生成)/PAY_SUCCESS/ACCEPT/DELIVER/COMPLETE/CANCEL/CANCEL_TIMEOUT',
    `operator_type` VARCHAR(10)  NOT NULL COMMENT '操作方：USER/MERCHANT/SYSTEM/ADMIN',
    `operator_id`   BIGINT       NULL COMMENT '操作人 id（SYSTEM 为 NULL）',
    `remark`        VARCHAR(255) NULL COMMENT '备注（如超时原因）',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (`id`),
    KEY `idx_order_status_log_order` (`order_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订单状态日志表';

-- ---------------------------------------------------------------------
-- 5.13 payment_record 支付记录表（M06）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `payment_record`;
CREATE TABLE `payment_record` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `payment_no`  VARCHAR(32)  NOT NULL COMMENT '支付流水号（业务幂等键）',
    `order_id`    BIGINT       NOT NULL COMMENT '订单 → orders.id',
    `order_no`    VARCHAR(32)  NOT NULL COMMENT '冗余订单号（对账/审计便利）',
    `user_id`     BIGINT       NOT NULL COMMENT '支付人 → user.id',
    `amount`      BIGINT       NOT NULL COMMENT '实付金额（分）',
    `channel`     VARCHAR(20)  NOT NULL DEFAULT 'MOCK' COMMENT '支付通道：MOCK(模拟)/预留 WECHAT/ALIPAY',
    `status`      VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SUCCESS/FAILED/REFUNDED',
    `pay_time`    DATETIME     NULL COMMENT '支付成功时间',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_payment_record_no` (`payment_no`),
    KEY `idx_payment_record_order` (`order_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '支付记录表';

-- ---------------------------------------------------------------------
-- 5.14 review 订单评价表（M08）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `order_id`    BIGINT       NOT NULL COMMENT '订单 → orders.id，一单一评',
    `user_id`     BIGINT       NOT NULL COMMENT '评价人 → user.id',
    `shop_id`     BIGINT       NOT NULL COMMENT '店铺 → shop.id（统计聚合）',
    `rating`      TINYINT      NOT NULL DEFAULT 5 COMMENT '评分 1~5 星（FR-08-01）',
    `content`     VARCHAR(500) NULL COMMENT '文字评价',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评价时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_order` (`order_id`),
    KEY `idx_review_shop` (`shop_id`, `rating`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '订单评价表';

-- ---------------------------------------------------------------------
-- 5.15 complaint 投诉表（M08）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `complaint`;
CREATE TABLE `complaint` (
    `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `complaint_no` VARCHAR(32)  NOT NULL COMMENT '投诉编号（唯一）',
    `user_id`      BIGINT       NOT NULL COMMENT '投诉人 → user.id',
    `order_id`     BIGINT       NULL COMMENT '关联订单 → orders.id（对店铺投诉可空）',
    `shop_id`      BIGINT       NOT NULL COMMENT '被投诉店铺',
    `reason_type`  VARCHAR(30)  NOT NULL COMMENT '原因类型：FOOD_SAFETY/SERVICE/DELIVERY/PRICE/OTHER',
    `content`      VARCHAR(500) NOT NULL COMMENT '投诉描述',
    `images`       VARCHAR(1000) NULL COMMENT '截图（逗号分隔路径）',
    `status`       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PROCESSING/RESOLVED/REJECTED',
    `result`       VARCHAR(500) NULL COMMENT '处理结果描述',
    `handler_id`   BIGINT       NULL COMMENT '处理管理员 → user.id',
    `handle_time`  DATETIME     NULL COMMENT '处理时间',
    `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_complaint_no` (`complaint_no`),
    KEY `idx_complaint_status` (`status`),
    KEY `idx_complaint_user` (`user_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '投诉表';

-- ---------------------------------------------------------------------
-- 5.16 admin_operation_log 管理操作日志表（可选，NFR-08）
-- 本期低优先级表，为保证后续审计扩展一并建表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `admin_operation_log`;
CREATE TABLE `admin_operation_log` (
    `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `operator_id`   BIGINT       NOT NULL COMMENT '操作管理员 → user.id',
    `operator_role` VARCHAR(20)  NOT NULL DEFAULT 'ADMIN' COMMENT '操作方角色',
    `action`        VARCHAR(30)  NOT NULL COMMENT '操作：DISABLE_USER/DISABLE_SHOP 等',
    `target_type`   VARCHAR(30)  NOT NULL COMMENT '对象类型：USER/SHOP/COMPLAINT…',
    `target_id`     BIGINT       NOT NULL COMMENT '对象 id',
    `detail`        VARCHAR(500) NULL COMMENT '操作详情',
    `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_admin_op_log_operator` (`operator_id`, `create_time`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '管理操作日志表';

-- ---------------------------------------------------------------------
-- 5.17 coupon 商家满减优惠券表（B-05 满减/优惠券，M04 商家发布 / M05 学生端展示）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `coupon`;
CREATE TABLE `coupon` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `shop_id`     BIGINT       NOT NULL COMMENT '所属店铺 → shop.id',
    `name`        VARCHAR(50)  NOT NULL COMMENT '优惠券名称（如"新人满减券"）',
    `threshold`   BIGINT       NOT NULL DEFAULT 0 COMMENT '使用门槛（分）：订单满多少可用',
    `discount`    BIGINT       NOT NULL DEFAULT 0 COMMENT '优惠金额（分）：满减减免多少',
    `member_only` TINYINT      NOT NULL DEFAULT 0 COMMENT '1=会员专享券 0=普通券（B-10，非会员不可使用）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=生效中 0=已停用（商家可下架）',
    `start_time`  DATETIME     NULL COMMENT '活动开始时间（可空=立即生效）',
    `end_time`    DATETIME     NULL COMMENT '活动结束时间（可空=长期有效）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_coupon_shop` (`shop_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '商家满减优惠券表';

-- ---------------------------------------------------------------------
-- 5.18 membership 会员开通记录表（B-10）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `membership`;
CREATE TABLE `membership` (
    `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`     BIGINT       NOT NULL COMMENT '会员用户 → user.id（一个用户多条开通历史，最新一条为当前态）',
    `cycle_type`  VARCHAR(10)  NOT NULL DEFAULT 'MONTH' COMMENT '套餐类型：MONTH=月度(30天) YEAR=年度(365天)',
    `start_time`  DATETIME     NOT NULL COMMENT '本次生效起始时间',
    `end_time`    DATETIME     NOT NULL COMMENT '本次生效结束时间（status=1 且 end_time > now 视为有效会员）',
    `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1=生效中 0=已失效（续期时历史记录统一置 0）',
    `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_membership_user` (`user_id`, `status`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会员开通记录表（B-10）';

-- =====================================================================
-- 初始化完成提示：已按《数据库设计文档》建 17 张表（含 B-10 扩展 membership）
-- =====================================================================