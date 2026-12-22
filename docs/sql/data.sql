-- =====================================================================
-- 校园外卖点餐平台 xiaoyuanwaimai 样例数据脚本
-- 依据：《数据库设计文档》V1.0 + 《接口设计文档》V1.0
-- 密码：统一为明文 123456 的 BCrypt 密文（NFR-04）
-- 金额字段一律以「分」为单位（BIGINT，D-06）
-- 说明：覆盖三角色用户、审核闭环、店铺菜单、购物车、
--       订单六态 + 状态日志全链路、支付、评价、投诉。
-- =====================================================================

USE `xiaoyuanwaimai`;
SET NAMES utf8mb4;

-- =====================================================================
-- 1. user 用户表（M01）
-- 1=管理员；2、3=学生；4~6=已入驻商家；7=待审核商家
-- =====================================================================
INSERT INTO `user` (`id`, `phone`, `password`, `nickname`, `avatar`, `role`, `status`) VALUES
(1, '13800000001', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '平台管理员', NULL, 'ADMIN', 1),
(2, '13800001111', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '阿豪', NULL, 'STUDENT', 1),
(3, '13800002222', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '小美', NULL, 'STUDENT', 1),
(4, '13900001111', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '老王餐厅', NULL, 'MERCHANT', 1),
(5, '13900002222', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '陈姐奶茶', NULL, 'MERCHANT', 1),
(6, '13900003333', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '小林果切', NULL, 'MERCHANT', 1),
(7, '13900004444', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '龙记烧腊', NULL, 'MERCHANT', 1);

-- =====================================================================
-- 2. user_address 收货地址表（M01/M06）—— 阿豪、小美各 1 条默认地址
-- =====================================================================
INSERT INTO `user_address` (`id`, `user_id`, `receiver_name`, `receiver_phone`, `detail`, `default_flag`) VALUES
(1, 2, '阿豪', '13800001111', '东区宿舍 3 栋 502', 1),
(2, 2, '阿豪', '13800001111', '第三教学楼 一楼大厅', 0),
(3, 3, '小美', '13800002222', '西区宿舍 7 栋 318', 1);

-- =====================================================================
-- 3. merchant_apply 商家入驻申请表（M02）
-- 申请 1~3 已通过（对应商家 4~6）；申请 4 待审核（对应商家 7）
-- =====================================================================
INSERT INTO `merchant_apply` (`id`, `apply_no`, `merchant_user_id`, `shop_name`, `shop_address`, `shop_category`, `contact_name`, `contact_phone`, `description`, `audit_status`) VALUES
(1, 'AP2026121200001', 4, '老王餐厅', '大学城美食街 12 号', 'FAST_FOOD', '王建国', '13900001111', '主打现炒盖饭，饭点出餐快', 'APPROVED'),
(2, 'AP2026121200002', 5, '陈姐奶茶', '大学城美食街 8 号', 'DRINK', '陈晓梅', '13900002222', '手作奶茶与果茶，可做热饮', 'APPROVED'),
(3, 'AP2026121200003', 6, '小林果切', '南门商业广场 A18', 'FRUIT', '林志彬', '13900003333', '当季鲜果现切现卖', 'APPROVED'),
(4, 'AP2026121400004', 7, '龙记烧腊', '东三街 26 号', 'MEAL', '龙德海', '13900004444', '港式烧腊饭、叉烧饭', 'PENDING');

-- =====================================================================
-- 4. merchant_cert 商家资质图片表（M02）—— 每申请 2 项资质
-- =====================================================================
INSERT INTO `merchant_cert` (`id`, `apply_id`, `cert_type`, `cert_url`) VALUES
(1, 1, 'LICENSE', '/uploads/apply/AP2026121200001/license.jpg'),
(2, 1, 'FOOD_CERT', '/uploads/apply/AP2026121200001/food_cert.jpg'),
(3, 2, 'LICENSE', '/uploads/apply/AP2026121200002/license.jpg'),
(4, 2, 'FOOD_CERT', '/uploads/apply/AP2026121200002/food_cert.jpg'),
(5, 3, 'LICENSE', '/uploads/apply/AP2026121200003/license.jpg'),
(6, 3, 'FOOD_CERT', '/uploads/apply/AP2026121200003/food_cert.jpg'),
(7, 4, 'LICENSE', '/uploads/apply/AP2026121400004/license.jpg'),
(8, 4, 'FOOD_CERT', '/uploads/apply/AP2026121400004/food_cert.jpg');

-- =====================================================================
-- 5. audit_record 审核记录表（M02/M09）—— 管理员 1 审核通过前三单
-- =====================================================================
INSERT INTO `audit_record` (`id`, `target_type`, `target_id`, `operator_id`, `action`, `remark`) VALUES
(1, 'SHOP_APPLY', 1, 1, 'APPROVE', '资质齐全，通过'),
(2, 'SHOP_APPLY', 2, 1, 'APPROVE', '资质齐全，通过'),
(3, 'SHOP_APPLY', 3, 1, 'APPROVE', '资质齐全，通过');

-- =====================================================================
-- 6. shop 店铺表（M03）—— 3 家已审核营业店铺（申请 4 对应商家尚无店铺）
-- =====================================================================
INSERT INTO `shop` (`id`, `merchant_user_id`, `name`, `logo`, `description`, `category`, `zone`, `address`, `contact_phone`, `min_price`, `delivery_fee`, `delivery_range`, `notices`, `estimated_delivery_min`, `license_url`, `food_cert_url`, `business_status`, `audit_status`, `open_time`, `close_time`, `month_sales`, `overall_rating`, `status`) VALUES
(1, 4, '老王餐厅', '/uploads/shop/1/logo.jpg', '现炒盖饭，半小时必达', 'FAST_FOOD', 'SCHOOL_TOWN', '大学城美食街 12 号', '13900001111', 1500, 200, '校园 2 公里内', '今日鸡扒饭特价 18 元', 30, '/uploads/shop/1/license.jpg', '/uploads/shop/1/food_cert.jpg', 1, 'APPROVED', '09:00:00', '21:00:00', 212, 4.5, 1),
(2, 5, '陈姐奶茶', '/uploads/shop/2/logo.jpg', '手作奶茶，甜度可选', 'DRINK', 'SCHOOL_TOWN', '大学城美食街 8 号', '13900002222', 1000, 100, '校园内配送', '周三第二杯半价', 25, '/uploads/shop/2/license.jpg', '/uploads/shop/2/food_cert.jpg', 1, 'APPROVED', '10:00:00', '22:30:00', 356, 4.7, 1),
(3, 6, '小林果切', '/uploads/shop/3/logo.jpg', '当季鲜果现切', 'FRUIT', 'SOUTH_GATE', '南门商业广场 A18', '13900003333', 1200, 150, '校园 1.5 公里内', '统一下午 5 点前下单当日达', 20, '/uploads/shop/3/license.jpg', '/uploads/shop/3/food_cert.jpg', 1, 'APPROVED', '10:00:00', '20:00:00', 98, 4.2, 1);

-- =====================================================================
-- 7. menu_category 菜品分类表（M04）
-- =====================================================================
INSERT INTO `menu_category` (`id`, `shop_id`, `name`, `sort_order`) VALUES
(1, 1, '招牌主食', 1),
(2, 1, '特色小吃', 2),
(3, 2, '经典奶茶', 1),
(4, 2, '鲜果茶', 2),
(5, 3, '现切水果', 1),
(6, 3, '鲜榨果汁', 2);

-- =====================================================================
-- 8. dish 菜品表（M04）—— 价格单位「分」
-- =====================================================================
INSERT INTO `dish` (`id`, `shop_id`, `category_id`, `name`, `image`, `price`, `description`, `tag`, `stock`, `status`, `month_sales`) VALUES
-- 老王餐厅（shop 1）
(1, 1, 1, '黑椒牛柳饭', '/uploads/dish/d1.jpg', 2200, '黑椒牛柳配时蔬', '微辣', NULL, 1, 88),
(2, 1, 1, '至尊鸡扒饭', '/uploads/dish/d2.jpg', 1800, '现煎鸡扒，多汁', '不辣', NULL, 1, 65),
(3, 1, 1, '酸菜鱼套餐', '/uploads/dish/d3.jpg', 2800, '酸菜鱼+米饭+小菜', '中辣', NULL, 0, 12),
(4, 1, 2, '香脆鸡米花', '/uploads/dish/d4.jpg', 900, '现炸鸡米花', '不辣', NULL, 1, 35),
(5, 1, 2, '黄金薯条', '/uploads/dish/d5.jpg', 600, '现炸薯条', '不辣', NULL, 1, 30),
-- 陈姐奶茶（shop 2）
(6, 2, 3, '波霸奶茶', '/uploads/dish/d6.jpg', 1200, '珍珠Q弹，可选甜度', '标准糖/少糖', NULL, 1, 120),
(7, 2, 3, '厚乳啵啵', '/uploads/dish/d7.jpg', 1300, '厚乳奶盖', '标准糖', NULL, 1, 90),
(8, 2, 4, '满杯百香果', '/uploads/dish/d8.jpg', 1500, '百香果+乌龙茶底', '少冰', NULL, 1, 110),
(9, 2, 4, '柠檬养乐多', '/uploads/dish/d9.jpg', 1100, '养乐多+青柠', '去冰', NULL, 1, 70),
-- 小林果切（shop 3）
(10, 3, 5, '缤纷果切拼盘', '/uploads/dish/d10.jpg', 1590, '当季水果四种', NULL, NULL, 1, 55),
(11, 3, 5, '西瓜盒', '/uploads/dish/d11.jpg', 990, '冰镇西瓜切盒', NULL, NULL, 1, 25),
(12, 3, 6, '鲜榨橙汁', '/uploads/dish/d12.jpg', 800, '现榨橙汁（无添加糖）', '无糖', NULL, 1, 18);

-- =====================================================================
-- 9. cart_item 购物车表（M06）
-- =====================================================================
INSERT INTO `cart_item` (`id`, `user_id`, `shop_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`) VALUES
(1, 2, 1, 1, '黑椒牛柳饭', '/uploads/dish/d1.jpg', 2200, 2),
(2, 2, 1, 4, '香脆鸡米花', '/uploads/dish/d4.jpg', 900, 1),
(3, 3, 2, 6, '波霸奶茶', '/uploads/dish/d6.jpg', 1200, 1);

-- =====================================================================
-- 10. orders 订单表（M06/M07）—— 覆盖六态
-- 金额校验：total_amount = dish_amount + delivery_fee
-- 订单号格式：yyyyMMddHHmmssSSS + 4 位随机（21 位，幂等键）
-- =====================================================================
INSERT INTO `orders` (`id`, `order_no`, `user_id`, `shop_id`, `receiver_name`, `receiver_phone`, `receiver_address`, `remark`, `delivery_type`, `dish_amount`, `delivery_fee`, `total_amount`, `status`, `version`, `pay_time`, `accept_time`, `estimated_time`, `cancel_reason`, `create_time`) VALUES
-- 订单1：已完成 COMPLETED（用户2 / 店1 / 黑椒牛柳饭x2 + 鸡米花x1 = 4400+900=5300 + 200 = 5500）
(1, '202612140900000010001', 2, 1, '阿豪', '13800001111', '东区宿舍 3 栋 502', NULL, 'SELF_DELIVERY', 5300, 200, 5500, 'COMPLETED', 0, '2026-12-14 09:15:00', '2026-12-14 09:16:00', '2026-12-14 09:45:00', NULL, '2026-12-14 09:00:00'),
-- 订单2：配送中 DELIVERING（用户2 / 店2 / 波霸奶茶x2 + 柠檬养乐多x1 = 2400+1100=3500 + 100 = 3600）
(2, '202612141000000020002', 2, 2, '阿豪', '13800001111', '第三教学楼 一楼大厅', '少冰', 'SELF_DELIVERY', 3500, 100, 3600, 'DELIVERING', 0, '2026-12-14 10:05:00', '2026-12-14 10:06:00', '2026-12-14 10:30:00', NULL, '2026-12-14 10:00:00'),
-- 订单3：制作中 PREPARING（用户3 / 店1 / 至尊鸡扒饭x1 = 1800 + 200 = 2000）
(3, '202612141100000030003', 3, 1, '小美', '13800002222', '西区宿舍 7 栋 318', '不要葱', 'SELF_DELIVERY', 1800, 200, 2000, 'PREPARING', 0, '2026-12-14 11:12:00', '2026-12-14 11:13:00', '2026-12-14 11:40:00', NULL, '2026-12-14 11:10:00'),
-- 订单4：待接单 PENDING_ACCEPT（用户3 / 店3 / 缤纷果切拼盘x1 = 1590 + 150 = 1740）
(4, '202612141200000040004', 3, 3, '小美', '13800002222', '西区宿舍 7 栋 318', '要整盒别散装', 'SELF_DELIVERY', 1590, 150, 1740, 'PENDING_ACCEPT', 0, '2026-12-14 12:02:00', NULL, '2026-12-14 12:25:00', NULL, '2026-12-14 12:00:00'),
-- 订单5：待支付 PENDING_PAYMENT（用户2 / 店3 / 西瓜盒x1 = 990 + 150 = 1140）—— 无支付记录
(5, '202612141300000050005', 2, 3, '阿豪', '13800001111', '东区宿舍 3 栋 502', NULL, 'SELF_DELIVERY', 990, 150, 1140, 'PENDING_PAYMENT', 0, NULL, NULL, NULL, NULL, '2026-12-14 13:02:00'),
-- 订单6：已取消 CANCELLED（用户3 / 店2 / 满杯百香果x1 = 1500 + 100 = 1600，支付后用户取消）
(6, '202612141400000060006', 3, 2, '小美', '13800002222', '西区宿舍 7 栋 318', NULL, 'SELF_DELIVERY', 1500, 100, 1600, 'CANCELLED', 0, '2026-12-14 14:05:00', NULL, NULL, '用户取消', '2026-12-14 14:00:00');

-- =====================================================================
-- 11. order_item 订单明细快照表（M07）
-- subtotal = dish_price × quantity；Σ subtotal 与 orders.dish_amount 一致
-- =====================================================================
INSERT INTO `order_item` (`id`, `order_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`, `subtotal`) VALUES
(1, 1, 1, '黑椒牛柳饭', '/uploads/dish/d1.jpg', 2200, 2, 4400),
(2, 1, 4, '香脆鸡米花', '/uploads/dish/d4.jpg', 900, 1, 900),
(3, 2, 6, '波霸奶茶', '/uploads/dish/d6.jpg', 1200, 2, 2400),
(4, 2, 9, '柠檬养乐多', '/uploads/dish/d9.jpg', 1100, 1, 1100),
(5, 3, 2, '至尊鸡扒饭', '/uploads/dish/d2.jpg', 1800, 1, 1800),
(6, 4, 10, '缤纷果切拼盘', '/uploads/dish/d10.jpg', 1590, 1, 1590),
(7, 5, 11, '西瓜盒', '/uploads/dish/d11.jpg', 990, 1, 990),
(8, 6, 8, '满杯百香果', '/uploads/dish/d8.jpg', 1500, 1, 1500);

-- =====================================================================
-- 12. order_status_log 订单状态日志表（M07）—— 全链路留痕（action 枚举对应文档）
-- =====================================================================
INSERT INTO `order_status_log` (`id`, `order_id`, `from_status`, `to_status`, `action`, `operator_type`, `operator_id`, `remark`, `create_time`) VALUES
-- 订单1 完成链路
(1, 1, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 2, '下单生成', '2026-12-14 09:00:00'),
(2, 1, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 2, '模拟支付成功', '2026-12-14 09:15:00'),
(3, 1, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 4, '商家接单', '2026-12-14 09:16:00'),
(4, 1, 'PREPARING', 'DELIVERING', 'DELIVER', 'MERCHANT', 4, '出餐配送', '2026-12-14 09:30:00'),
(5, 1, 'DELIVERING', 'COMPLETED', 'COMPLETE', 'USER', 2, '确认收货', '2026-12-14 09:55:00'),
-- 订单2 链路（到配送中）
(6, 2, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 2, '下单生成', '2026-12-14 10:00:00'),
(7, 2, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 2, '模拟支付成功', '2026-12-14 10:05:00'),
(8, 2, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 5, '商家接单', '2026-12-14 10:06:00'),
(9, 2, 'PREPARING', 'DELIVERING', 'DELIVER', 'MERCHANT', 5, '出餐配送', '2026-12-14 10:18:00'),
-- 订单3 链路（到制作中）
(10, 3, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 3, '下单生成', '2026-12-14 11:10:00'),
(11, 3, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 3, '模拟支付成功', '2026-12-14 11:12:00'),
(12, 3, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 4, '商家接单', '2026-12-14 11:13:00'),
-- 订单4 链路（到待接单）
(13, 4, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 3, '下单生成', '2026-12-14 12:00:00'),
(14, 4, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 3, '模拟支付成功', '2026-12-14 12:02:00'),
-- 订单5 链路（仅下单）
(15, 5, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 2, '下单生成', '2026-12-14 13:02:00'),
-- 订单6 链路（支付成功后用户取消）
(16, 6, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 3, '下单生成', '2026-12-14 14:00:00'),
(17, 6, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 3, '模拟支付成功', '2026-12-14 14:05:00'),
(18, 6, 'PENDING_ACCEPT', 'CANCELLED', 'CANCEL', 'USER', 3, '用户取消', '2026-12-14 14:10:00');

-- =====================================================================
-- 13. payment_record 支付记录表（M06）
-- 订单5（未支付）无记录；订单6 取消 → 流水标记 REFUNDED
-- =====================================================================
INSERT INTO `payment_record` (`id`, `payment_no`, `order_id`, `order_no`, `user_id`, `amount`, `channel`, `status`, `pay_time`, `create_time`) VALUES
(1, 'PAY20261214090100001', 1, '202612140900000010001', 2, 5500, 'MOCK', 'SUCCESS', '2026-12-14 09:15:00', '2026-12-14 09:15:00'),
(2, 'PAY20261214100100002', 2, '202612141000000020002', 2, 3600, 'MOCK', 'SUCCESS', '2026-12-14 10:05:00', '2026-12-14 10:05:00'),
(3, 'PAY20261214110100003', 3, '202612141100000030003', 3, 2000, 'MOCK', 'SUCCESS', '2026-12-14 11:12:00', '2026-12-14 11:12:00'),
(4, 'PAY20261214120100004', 4, '202612141200000040004', 3, 1740, 'MOCK', 'SUCCESS', '2026-12-14 12:02:00', '2026-12-14 12:02:00'),
(5, 'PAY20261214140100005', 6, '202612141400000060006', 3, 1600, 'MOCK', 'REFUNDED', '2026-12-14 14:05:00', '2026-12-14 14:05:00');

-- =====================================================================
-- 14. review 订单评价表（M08）—— 订单1 一单一评
-- =====================================================================
INSERT INTO `review` (`id`, `order_id`, `user_id`, `shop_id`, `rating`, `content`) VALUES
(1, 1, 2, 1, 5, '出餐快，牛柳饭分量足，五星好评！');

-- =====================================================================
-- 15. complaint 投诉表（M08）—— 已处理投诉 1 条
-- =====================================================================
INSERT INTO `complaint` (`id`, `complaint_no`, `user_id`, `order_id`, `shop_id`, `reason_type`, `content`, `images`, `status`, `result`, `handler_id`, `handle_time`) VALUES
(1, 'CP20261214150000001', 3, 1, 1, 'SERVICE', '鸡米花有点干，希望以后注意火候', NULL, 'RESOLVED', '已与商家沟通整改出餐标准', 1, '2026-12-14 16:00:00');

-- =====================================================================
-- 16. 扩充样例：新增 3 家营业商家 + 2 位学生 + 3 条订单
--     （丰富学生端首页 / 商家详情 / 菜品详情 / 订单列表展示）
-- =====================================================================
-- 追加用户：8~10 商家（已入驻）、11~12 学生
-- =====================================================================
INSERT INTO `user` (`id`, `phone`, `password`, `nickname`, `avatar`, `role`, `status`) VALUES
(8, '13900005555', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '兰州牛肉面', NULL, 'MERCHANT', 1),
(9, '13900006666', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '疯狂炸鸡', NULL, 'MERCHANT', 1),
(10, '13900007777', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '果语鲜茶', NULL, 'MERCHANT', 1),
(11, '13800003333', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '浩然', NULL, 'STUDENT', 1),
(12, '13800004444', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '梓萱', NULL, 'STUDENT', 1);

-- 追加收货地址（M01/M06）—— 浩然、梓萱各 1 条
-- =====================================================================
INSERT INTO `user_address` (`id`, `user_id`, `receiver_name`, `receiver_phone`, `detail`, `default_flag`) VALUES
(4, 11, '浩然', '13800003333', '东区宿舍 5 栋 209', 1),
(5, 12, '梓萱', '13800004444', '西区宿舍 6 栋 403', 1);

-- =====================================================================
-- 追加商家入驻申请（M02）—— 5~7 已通过（对应商家 8~10）
-- =====================================================================
INSERT INTO `merchant_apply` (`id`, `apply_no`, `merchant_user_id`, `shop_name`, `shop_address`, `shop_category`, `contact_name`, `contact_phone`, `description`, `audit_status`) VALUES
(5, 'AP2026121500005', 8, '兰州牛肉面', '大学城美食街 3 号', 'MEAL', '马建军', '13900005555', '正宗兰州牛肉面，汤鲜面劲', 'APPROVED'),
(6, 'AP2026121500006', 9, '疯狂炸鸡', '北门小吃街 21 号', 'FAST_FOOD', '王大明', '13900006666', '现炸鸡腿堡与鸡翅，出餐快', 'APPROVED'),
(7, 'AP2026121500007', 10, '果语鲜茶', '南门广场 B2 座一层', 'DRINK', '刘洋', '13900007777', '当季水果现调鲜果茶', 'APPROVED');

-- =====================================================================
-- 追加商家资质图片（M02）—— 每申请 2 项资质
-- =====================================================================
INSERT INTO `merchant_cert` (`id`, `apply_id`, `cert_type`, `cert_url`) VALUES
(9, 5, 'LICENSE', '/uploads/apply/AP2026121500005/license.jpg'),
(10, 5, 'FOOD_CERT', '/uploads/apply/AP2026121500005/food_cert.jpg'),
(11, 6, 'LICENSE', '/uploads/apply/AP2026121500006/license.jpg'),
(12, 6, 'FOOD_CERT', '/uploads/apply/AP2026121500006/food_cert.jpg'),
(13, 7, 'LICENSE', '/uploads/apply/AP2026121500007/license.jpg'),
(14, 7, 'FOOD_CERT', '/uploads/apply/AP2026121500007/food_cert.jpg');

-- =====================================================================
-- 追加审核记录（M02/M09）
-- =====================================================================
INSERT INTO `audit_record` (`id`, `target_type`, `target_id`, `operator_id`, `action`, `remark`) VALUES
(4, 'SHOP_APPLY', 5, 1, 'APPROVE', '资质齐全，通过'),
(5, 'SHOP_APPLY', 6, 1, 'APPROVE', '资质齐全，通过'),
(6, 'SHOP_APPLY', 7, 1, 'APPROVE', '资质齐全，通过');

-- =====================================================================
-- 追加店铺（M03）—— 3 家新增营业店铺
-- =====================================================================
INSERT INTO `shop` (`id`, `merchant_user_id`, `name`, `logo`, `description`, `category`, `zone`, `address`, `contact_phone`, `min_price`, `delivery_fee`, `delivery_range`, `notices`, `estimated_delivery_min`, `license_url`, `food_cert_url`, `business_status`, `audit_status`, `open_time`, `close_time`, `month_sales`, `overall_rating`, `status`) VALUES
(4, 8, '兰州牛肉面', '/uploads/shop/4/logo.jpg', '现拉现煮，汤鲜面劲', 'MEAL', 'SCHOOL_TOWN', '大学城美食街 3 号', '13900005555', 1000, 150, '校园 2 公里内', '新店开业，满 30 减 5', 20, '/uploads/shop/4/license.jpg', '/uploads/shop/4/food_cert.jpg', 1, 'APPROVED', '09:30:00', '21:30:00', 145, 4.6, 1),
(5, 9, '疯狂炸鸡', '/uploads/shop/5/logo.jpg', '现炸鸡腿堡与整只鸡翅', 'FAST_FOOD', 'NORTH_GATE', '北门小吃街 21 号', '13900006666', 1200, 200, '校园 2 公里内', '下午茶时段炸鸡买一送一', 25, '/uploads/shop/5/license.jpg', '/uploads/shop/5/food_cert.jpg', 1, 'APPROVED', '10:00:00', '23:00:00', 88, 4.3, 1),
(6, 10, '果语鲜茶', '/uploads/shop/6/logo.jpg', '当季水果现调茶饮', 'DRINK', 'SOUTH_GATE', '南门广场 B2 座一层', '13900007777', 900, 100, '校园 1.5 公里内', '水果茶第二杯 8 折', 20, '/uploads/shop/6/license.jpg', '/uploads/shop/6/food_cert.jpg', 1, 'APPROVED', '10:00:00', '22:00:00', 203, 4.4, 1);

-- =====================================================================
-- 追加菜品分类（M04）
-- =====================================================================
INSERT INTO `menu_category` (`id`, `shop_id`, `name`, `sort_order`) VALUES
(7, 4, '招牌面食', 1),
(8, 4, '小食凉菜', 2),
(9, 5, '人气炸鸡', 1),
(10, 5, '小食饮品', 2),
(11, 6, '鲜果茶', 1),
(12, 6, '特调果饮', 2);

-- =====================================================================
-- 追加菜品（M04）—— 价格单位「分」
-- =====================================================================
INSERT INTO `dish` (`id`, `shop_id`, `category_id`, `name`, `image`, `price`, `description`, `tag`, `stock`, `status`, `month_sales`) VALUES
-- 兰州牛肉面（shop 4）
(13, 4, 7, '兰州牛肉面', '/uploads/dish/d13.jpg', 1600, '一清二白三红四绿', '毛细/二细', NULL, 1, 78),
(14, 4, 7, '红烧牛肉面', '/uploads/dish/d14.jpg', 2000, '大块红烧牛肉', '微辣', NULL, 1, 52),
(15, 4, 7, '葱油拌面', '/uploads/dish/d15.jpg', 1400, '葱油香气浓郁', '不辣', NULL, 1, 40),
(16, 4, 8, '凉拌黄瓜', '/uploads/dish/d16.jpg', 800, '爽口开胃', '蒜香', NULL, 1, 30),
(17, 4, 8, '酱卤蛋', '/uploads/dish/d17.jpg', 200, '入味卤蛋', '不辣', NULL, 1, 66),
-- 疯狂炸鸡（shop 5）
(18, 5, 9, '香辣鸡腿堡', '/uploads/dish/d18.jpg', 1580, '整只鸡腿现炸', '微辣', NULL, 1, 49),
(19, 5, 9, '脆皮炸鸡翅', '/uploads/dish/d19.jpg', 2200, '鸡翅 4 只装', '香辣/五香', NULL, 1, 42),
(20, 5, 10, '黄金鸡块', '/uploads/dish/d20.jpg', 1200, '外酥里嫩', '配番茄酱', NULL, 1, 55),
(21, 5, 10, '冰爽可乐', '/uploads/dish/d21.jpg', 500, '大杯加冰', '加冰', NULL, 1, 60),
-- 果语鲜茶（shop 6）
(22, 6, 11, '草莓多多', '/uploads/dish/d22.jpg', 1600, '鲜草莓+奶盖', '标准糖', NULL, 1, 66),
(23, 6, 11, '百香果茶', '/uploads/dish/d23.jpg', 1400, '百香果+青柠', '少冰', NULL, 1, 70),
(24, 6, 12, '芒果椰椰', '/uploads/dish/d24.jpg', 1800, '芒果+西米+椰汁', '冰', NULL, 1, 38);

-- =====================================================================
-- 追加购物车项（M06）—— 浩然已加购炸鸡、酱卤蛋
-- =====================================================================
INSERT INTO `cart_item` (`id`, `user_id`, `shop_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`) VALUES
(4, 11, 5, 18, '香辣鸡腿堡', '/uploads/dish/d18.jpg', 1580, 1),
(5, 11, 5, 20, '黄金鸡块', '/uploads/dish/d20.jpg', 1200, 1),
(6, 12, 4, 13, '兰州牛肉面', '/uploads/dish/d13.jpg', 1600, 2);

-- =====================================================================
-- 追加订单（M06/M07）—— 新增三种状态示例
-- 金额校验：total_amount = dish_amount + delivery_fee
-- =====================================================================
INSERT INTO `orders` (`id`, `order_no`, `user_id`, `shop_id`, `receiver_name`, `receiver_phone`, `receiver_address`, `remark`, `delivery_type`, `dish_amount`, `delivery_fee`, `total_amount`, `status`, `version`, `pay_time`, `accept_time`, `estimated_time`, `cancel_reason`, `create_time`) VALUES
-- 订单7：已完成 COMPLETED（用户2 / 店4 / 红烧牛肉面x1 + 酱卤蛋x2 = 2000+400=2400 + 150 = 2550）—— 已评价
(7, '202612151130000070007', 2, 4, '阿豪', '13800001111', '东区宿舍 3 栋 502', '面要筋道一点', 'SELF_DELIVERY', 2400, 150, 2550, 'COMPLETED', 0, '2026-12-15 11:45:00', '2026-12-15 11:46:00', '2026-12-15 12:10:00', NULL, '2026-12-15 11:30:00'),
-- 订单8：配送中 DELIVERING（用户11 / 店5 / 鸡腿堡+鸡块+可乐 = 1580+1200+500=3280 + 200 = 3480）
(8, '202612151500000080008', 11, 5, '浩然', '13800003333', '东区宿舍 5 栋 209', NULL, 'SELF_DELIVERY', 3280, 200, 3480, 'DELIVERING', 0, '2026-12-15 15:10:00', '2026-12-15 15:11:00', '2026-12-15 15:35:00', NULL, '2026-12-15 15:00:00'),
-- 订单9：待接单 PENDING_ACCEPT（用户12 / 店4 / 兰州牛肉面x2 = 3200 + 150 = 3350）
(9, '202612151600000090009', 12, 4, '梓萱', '13800004444', '西区宿舍 6 栋 403', '晚点再送', 'SELF_DELIVERY', 3200, 150, 3350, 'PENDING_ACCEPT', 0, '2026-12-15 16:05:00', NULL, '2026-12-15 16:30:00', NULL, '2026-12-15 16:00:00');

-- =====================================================================
-- 追加订单明细（M07）—— Σsubtotal 与 orders.dish_amount 一致
-- =====================================================================
INSERT INTO `order_item` (`id`, `order_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`, `subtotal`) VALUES
(9, 7, 14, '红烧牛肉面', '/uploads/dish/d14.jpg', 2000, 1, 2000),
(10, 7, 17, '酱卤蛋', '/uploads/dish/d17.jpg', 200, 2, 400),
(11, 8, 18, '香辣鸡腿堡', '/uploads/dish/d18.jpg', 1580, 1, 1580),
(12, 8, 20, '黄金鸡块', '/uploads/dish/d20.jpg', 1200, 1, 1200),
(13, 8, 21, '冰爽可乐', '/uploads/dish/d21.jpg', 500, 1, 500),
(14, 9, 13, '兰州牛肉面', '/uploads/dish/d13.jpg', 1600, 2, 3200);

-- =====================================================================
-- 追加订单状态日志（M07）—— 全链路留痕
-- =====================================================================
INSERT INTO `order_status_log` (`id`, `order_id`, `from_status`, `to_status`, `action`, `operator_type`, `operator_id`, `remark`, `create_time`) VALUES
-- 订单7 完成链路
(19, 7, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 2, '下单生成', '2026-12-15 11:30:00'),
(20, 7, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 2, '模拟支付成功', '2026-12-15 11:45:00'),
(21, 7, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 8, '商家接单', '2026-12-15 11:46:00'),
(22, 7, 'PREPARING', 'DELIVERING', 'DELIVER', 'MERCHANT', 8, '出餐配送', '2026-12-15 12:00:00'),
(23, 7, 'DELIVERING', 'COMPLETED', 'COMPLETE', 'USER', 2, '确认收货', '2026-12-15 12:20:00'),
-- 订单8 链路（到配送中）
(24, 8, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 11, '下单生成', '2026-12-15 15:00:00'),
(25, 8, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 11, '模拟支付成功', '2026-12-15 15:10:00'),
(26, 8, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 9, '商家接单', '2026-12-15 15:11:00'),
(27, 8, 'PREPARING', 'DELIVERING', 'DELIVER', 'MERCHANT', 9, '出餐配送', '2026-12-15 15:22:00'),
-- 订单9 链路（到待接单）
(28, 9, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 12, '下单生成', '2026-12-15 16:00:00'),
(29, 9, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 12, '模拟支付成功', '2026-12-15 16:05:00');

-- =====================================================================
-- 追加支付记录（M06）—— 订单7/8/9 均已支付
-- =====================================================================
INSERT INTO `payment_record` (`id`, `payment_no`, `order_id`, `order_no`, `user_id`, `amount`, `channel`, `status`, `pay_time`, `create_time`) VALUES
(6, 'PAY20261215114500006', 7, '202612151130000070007', 2, 2550, 'MOCK', 'SUCCESS', '2026-12-15 11:45:00', '2026-12-15 11:45:00'),
(7, 'PAY20261215151000007', 8, '202612151500000080008', 11, 3480, 'MOCK', 'SUCCESS', '2026-12-15 15:10:00', '2026-12-15 15:10:00'),
(8, 'PAY20261215160500008', 9, '202612151600000090009', 12, 3350, 'MOCK', 'SUCCESS', '2026-12-15 16:05:00', '2026-12-15 16:05:00');

-- =====================================================================
-- 追加评价（M08）—— 订单7 一单一评
-- =====================================================================
INSERT INTO `review` (`id`, `order_id`, `user_id`, `shop_id`, `rating`, `content`) VALUES
(2, 7, 2, 4, 5, '牛肉面汤头很鲜，配送也快，下次还会回购！');

-- =====================================================================
-- 17. 扩充样例：再新增 3 家营业商家（首页商家列表 6 → 9 家）
-- =====================================================================
-- 追加用户：13~15 商家（已入驻）
-- =====================================================================
INSERT INTO `user` (`id`, `phone`, `password`, `nickname`, `avatar`, `role`, `status`) VALUES
(13, '13900008888', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '张姐煎饼', NULL, 'MERCHANT', 1),
(14, '13900009999', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '喻记麻辣烫', NULL, 'MERCHANT', 1),
(15, '13900001001', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '好味多超市', NULL, 'MERCHANT', 1);

-- =====================================================================
-- 追加商家入驻申请（M02）—— 8~10 已通过（对应商家 13~15）
-- =====================================================================
INSERT INTO `merchant_apply` (`id`, `apply_no`, `merchant_user_id`, `shop_name`, `shop_address`, `shop_category`, `contact_name`, `contact_phone`, `description`, `audit_status`) VALUES
(8, 'AP2026121600008', 13, '张姐煎饼', '北门小吃街 5 号', 'FAST_FOOD', '张秀英', '13900008888', '杂粮煎饼现摊现卖，早餐必备', 'APPROVED'),
(9, 'AP2026121600009', 14, '喻记麻辣烫', '大学城美食街 20 号', 'MEAL', '喻志强', '13900009999', '自选麻辣烫，汤底可调', 'APPROVED'),
(10, 'AP2026121600010', 15, '好味多超市', '南门商业广场 A6', 'FRUIT', '黄家明', '13900001001', '休闲零食与当季水果', 'APPROVED');

-- =====================================================================
-- 追加商家资质图片（M02）—— 每申请 2 项资质
-- =====================================================================
INSERT INTO `merchant_cert` (`id`, `apply_id`, `cert_type`, `cert_url`) VALUES
(15, 8, 'LICENSE', '/uploads/apply/AP2026121600008/license.jpg'),
(16, 8, 'FOOD_CERT', '/uploads/apply/AP2026121600008/food_cert.jpg'),
(17, 9, 'LICENSE', '/uploads/apply/AP2026121600009/license.jpg'),
(18, 9, 'FOOD_CERT', '/uploads/apply/AP2026121600009/food_cert.jpg'),
(19, 10, 'LICENSE', '/uploads/apply/AP2026121600010/license.jpg'),
(20, 10, 'FOOD_CERT', '/uploads/apply/AP2026121600010/food_cert.jpg');

-- =====================================================================
-- 追加审核记录（M02/M09）
-- =====================================================================
INSERT INTO `audit_record` (`id`, `target_type`, `target_id`, `operator_id`, `action`, `remark`) VALUES
(7, 'SHOP_APPLY', 8, 1, 'APPROVE', '资质齐全，通过'),
(8, 'SHOP_APPLY', 9, 1, 'APPROVE', '资质齐全，通过'),
(9, 'SHOP_APPLY', 10, 1, 'APPROVE', '资质齐全，通过');

-- =====================================================================
-- 追加店铺（M03）—— 新增 3 家营业店铺
-- =====================================================================
INSERT INTO `shop` (`id`, `merchant_user_id`, `name`, `logo`, `description`, `category`, `zone`, `address`, `contact_phone`, `min_price`, `delivery_fee`, `delivery_range`, `notices`, `estimated_delivery_min`, `license_url`, `food_cert_url`, `business_status`, `audit_status`, `open_time`, `close_time`, `month_sales`, `overall_rating`, `status`) VALUES
(7, 13, '张姐煎饼', '/uploads/shop/7/logo.jpg', '杂粮煎饼现摊现卖', 'FAST_FOOD', 'NORTH_GATE', '北门小吃街 5 号', '13900008888', 800, 100, '校园 1 公里内', '早餐时段免配送费', 15, '/uploads/shop/7/license.jpg', '/uploads/shop/7/food_cert.jpg', 1, 'APPROVED', '06:30:00', '19:30:00', 168, 4.4, 1),
(8, 14, '喻记麻辣烫', '/uploads/shop/8/logo.jpg', '自选麻辣烫，按斤计价', 'MEAL', 'SCHOOL_TOWN', '大学城美食街 20 号', '13900009999', 1200, 150, '校园 2 公里内', '微辣/中辣/香辣汤底自选', 30, '/uploads/shop/8/license.jpg', '/uploads/shop/8/food_cert.jpg', 1, 'APPROVED', '10:00:00', '22:30:00', 132, 4.5, 1),
(9, 15, '好味多超市', '/uploads/shop/9/logo.jpg', '休闲零食与当季水果', 'FRUIT', 'SOUTH_GATE', '南门商业广场 A6', '13900001001', 900, 200, '校园 3 公里内', '零食满 39 减 5', 25, '/uploads/shop/9/license.jpg', '/uploads/shop/9/food_cert.jpg', 1, 'APPROVED', '08:00:00', '22:00:00', 206, 4.1, 1);

-- =====================================================================
-- 追加菜品分类（M04）
-- =====================================================================
INSERT INTO `menu_category` (`id`, `shop_id`, `name`, `sort_order`) VALUES
(13, 7, '招牌煎饼', 1),
(14, 7, '粥饮品', 2),
(15, 8, '自选食材', 1),
(16, 8, '主食加料', 2),
(17, 9, '当季水果', 1),
(18, 9, '休闲零食', 2);

-- =====================================================================
-- 追加菜品（M04）—— 价格单位「分」
-- =====================================================================
INSERT INTO `dish` (`id`, `shop_id`, `category_id`, `name`, `image`, `price`, `description`, `tag`, `stock`, `status`, `month_sales`) VALUES
-- 张姐煎饼（shop 7）
(25, 7, 13, '里脊双拼煎饼', '/uploads/dish/d25.jpg', 850, '里脊+培根，秘制酱料', '不辣', NULL, 1, 92),
(26, 7, 13, '原味杂粮煎饼', '/uploads/dish/d26.jpg', 600, '杂粮饼皮，现摊现卖', '不辣', NULL, 1, 58),
(27, 7, 13, '火腿鸡蛋煎饼', '/uploads/dish/d27.jpg', 700, '火腿+煎蛋，分量十足', '不辣', NULL, 1, 66),
(28, 7, 14, '现磨豆浆', '/uploads/dish/d28.jpg', 350, '黄豆现磨，热饮', '热/冰', NULL, 1, 80),
(29, 7, 14, '南瓜小米粥', '/uploads/dish/d29.jpg', 500, '小份现熬，早餐首选', '热', NULL, 1, 42),
-- 喻记麻辣烫（shop 8）
(30, 8, 15, '自选麻辣烫（小份）', '/uploads/dish/d30.jpg', 1500, '自选素菜荤菜约 500g', '微辣/中辣/香辣', NULL, 1, 61),
(31, 8, 15, '自选麻辣烫（大份）', '/uploads/dish/d31.jpg', 2200, '自选素菜荤菜约 800g', '微辣/中辣/香辣', NULL, 1, 47),
(32, 8, 16, '肥牛加料', '/uploads/dish/d32.jpg', 1200, '精选肥牛卷，单份加料', '不辣', NULL, 1, 55),
(33, 8, 16, '方便面加面', '/uploads/dish/d33.jpg', 300, '劲道方便面，入锅即食', NULL, NULL, 1, 70),
(34, 8, 16, '豆皮套餐', '/uploads/dish/d34.jpg', 1000, '豆皮+豆泡+海带组合', '不辣', NULL, 1, 28),
-- 好味多超市（shop 9）
(35, 9, 17, '苹果盒装', '/uploads/dish/d35.jpg', 700, '当季红富士，约 3 个', NULL, NULL, 1, 44),
(36, 9, 17, '香蕉一串', '/uploads/dish/d36.jpg', 500, '新鲜香蕉约 4 根', NULL, NULL, 1, 50),
(37, 9, 17, '千禧圣女果', '/uploads/dish/d37.jpg', 800, '颗颗爆汁，约 300g', NULL, NULL, 1, 36),
(38, 9, 18, '薯片大礼包', '/uploads/dish/d38.jpg', 900, '经典三口味组合装', '膨化零食', NULL, 1, 32),
(39, 9, 18, '热狗面包', '/uploads/dish/d39.jpg', 750, '即开即食，奶油夹心', '烘焙', NULL, 1, 41);

-- =====================================================================
-- 追加购物车项（M06）—— 浩然加购煎饼，梓萱加购麻辣烫
-- =====================================================================
INSERT INTO `cart_item` (`id`, `user_id`, `shop_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`) VALUES
(7, 11, 7, 26, '原味杂粮煎饼', '/uploads/dish/d26.jpg', 600, 2),
(8, 11, 7, 28, '现磨豆浆', '/uploads/dish/d28.jpg', 350, 1),
(9, 12, 8, 31, '自选麻辣烫（大份）', '/uploads/dish/d31.jpg', 2200, 1),
(10, 12, 8, 33, '方便面加面', '/uploads/dish/d33.jpg', 300, 1);

-- =====================================================================
-- 追加订单（M06/M07）—— 补充 2 条新店订单
-- 金额校验：total_amount = dish_amount + delivery_fee
-- =====================================================================
INSERT INTO `orders` (`id`, `order_no`, `user_id`, `shop_id`, `receiver_name`, `receiver_phone`, `receiver_address`, `remark`, `delivery_type`, `dish_amount`, `delivery_fee`, `total_amount`, `status`, `version`, `pay_time`, `accept_time`, `estimated_time`, `cancel_reason`, `create_time`) VALUES
-- 订单10：已完成 COMPLETED（用户11 / 店7 / 双拼煎饼+豆浆 = 850+350=1200 + 100 = 1300）
(10, '202612160800000011001', 11, 7, '浩然', '13800003333', '东区宿舍 5 栋 209', NULL, 'SELF_DELIVERY', 1200, 100, 1300, 'COMPLETED', 0, '2026-12-16 08:20:00', '2026-12-16 08:21:00', '2026-12-16 08:36:00', NULL, '2026-12-16 08:00:00'),
-- 订单11：拒收/已退款说明例（用户12 / 店8 / 麻辣烫大份+加面 = 2200+300=2500 + 150 = 2650）
(11, '202612161200000011001', 12, 8, '梓萱', '13800004444', '西区宿舍 6 栋 403', '要中辣', 'SELF_DELIVERY', 2500, 150, 2650, 'COMPLETED', 0, '2026-12-16 12:20:00', '2026-12-16 12:21:00', '2026-12-16 12:55:00', NULL, '2026-12-16 12:00:00');

-- =====================================================================
-- 追加订单明细（M07）—— Σsubtotal 与 orders.dish_amount 一致
-- =====================================================================
INSERT INTO `order_item` (`id`, `order_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`, `subtotal`) VALUES
(15, 10, 25, '里脊双拼煎饼', '/uploads/dish/d25.jpg', 850, 1, 850),
(16, 10, 28, '现磨豆浆', '/uploads/dish/d28.jpg', 350, 1, 350),
(17, 11, 31, '自选麻辣烫（大份）', '/uploads/dish/d31.jpg', 2200, 1, 2200),
(18, 11, 33, '方便面加面', '/uploads/dish/d33.jpg', 300, 1, 300);

-- =====================================================================
-- 追加订单状态日志（M07）—— 全链路留痕
-- =====================================================================
INSERT INTO `order_status_log` (`id`, `order_id`, `from_status`, `to_status`, `action`, `operator_type`, `operator_id`, `remark`, `create_time`) VALUES
-- 订单10 链路（已完成）
(30, 10, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 11, '下单生成', '2026-12-16 08:00:00'),
(31, 10, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 11, '模拟支付成功', '2026-12-16 08:20:00'),
(32, 10, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 13, '商家接单', '2026-12-16 08:21:00'),
(33, 10, 'PREPARING', 'DELIVERING', 'DELIVER', 'MERCHANT', 13, '出餐配送', '2026-12-16 08:25:00'),
(34, 10, 'DELIVERING', 'COMPLETED', 'COMPLETE', 'USER', 11, '确认收货', '2026-12-16 08:40:00'),
-- 订单11 链路（已完成）
(35, 11, NULL, 'PENDING_PAYMENT', 'CREATE', 'USER', 12, '下单生成', '2026-12-16 12:00:00'),
(36, 11, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 12, '模拟支付成功', '2026-12-16 12:20:00'),
(37, 11, 'PENDING_ACCEPT', 'PREPARING', 'ACCEPT', 'MERCHANT', 14, '商家接单', '2026-12-16 12:21:00'),
(38, 11, 'PREPARING', 'DELIVERING', 'DELIVER', 'MERCHANT', 14, '出餐配送', '2026-12-16 12:35:00'),
(39, 11, 'DELIVERING', 'COMPLETED', 'COMPLETE', 'USER', 12, '确认收货', '2026-12-16 12:55:00');

-- =====================================================================
-- 追加支付记录（M06）—— 订单10/11 均已支付
-- =====================================================================
INSERT INTO `payment_record` (`id`, `payment_no`, `order_id`, `order_no`, `user_id`, `amount`, `channel`, `status`, `pay_time`, `create_time`) VALUES
(9, 'PAY20261216082000009', 10, '202612160800000011001', 11, 1300, 'MOCK', 'SUCCESS', '2026-12-16 08:20:00', '2026-12-16 08:20:00'),
(10, 'PAY20261216122000010', 11, '202612161200000011001', 12, 2650, 'MOCK', 'SUCCESS', '2026-12-16 12:20:00', '2026-12-16 12:20:00');

-- =====================================================================
-- 追加评价（M08）—— 订单11 已评价
-- =====================================================================
INSERT INTO `review` (`id`, `order_id`, `user_id`, `shop_id`, `rating`, `content`) VALUES
(3, 11, 12, 8, 4, '麻辣烫汤底很足，自选方便，就是高峰期出餐稍微慢了点。');

-- =====================================================================
-- 样例数据完成：15 用户 / 5 地址 / 10 申请 / 9 店铺 / 18 分类 / 39 菜品 /
-- 10 购物车项 / 11 订单（六态）/ 18 订单明细 / 39 状态日志 / 10 支付 / 3 评价 / 1 投诉
-- =====================================================================