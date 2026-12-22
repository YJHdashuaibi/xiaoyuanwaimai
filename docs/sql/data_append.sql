-- =====================================================================
-- 校园外卖点餐平台 追加样例数据（幂等增量脚本）
-- 场景：现库中仅导入了首批 3 家店铺（id 1-3），本脚本将补充追加的
--       6 家营业店铺（id 4-9）及配套菜品/购物车/订单/评价全链路数据，
--       使首页商家列表从 3 家扩展到 9 家。
-- 用法：在已初始化的 xiaoyuanwaimai 库上直接执行本脚本（可重复执行）。
-- 说明：INSERT IGNORE 保证已存在的记录被跳过，避免主键冲突中断。
--       （全量重跑 docs/sql/data.sql 会因主键冲突失败，请勿这样做）
-- 依据：《数据库设计文档》V1.0 + 《接口设计文档》V1.0
-- 金额字段一律以「分」为单位（BIGINT）；密码为 123456 的 BCrypt 密文。
-- =====================================================================

USE `xiaoyuanwaimai`;
SET NAMES utf8mb4;

-- =====================================================================
-- 1. user 用户表（M01）—— 追加商家 8~10、13~15 与 学生 11~12
-- =====================================================================
INSERT IGNORE INTO `user` (`id`, `phone`, `password`, `nickname`, `avatar`, `role`, `status`) VALUES
(8, '13900005555', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '兰州牛肉面', NULL, 'MERCHANT', 1),
(9, '13900006666', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '疯狂炸鸡', NULL, 'MERCHANT', 1),
(10, '13900007777', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '果语鲜茶', NULL, 'MERCHANT', 1),
(11, '13800003333', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '浩然', NULL, 'STUDENT', 1),
(12, '13800004444', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '梓萱', NULL, 'STUDENT', 1),
(13, '13900008888', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '张姐煎饼', NULL, 'MERCHANT', 1),
(14, '13900009999', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '喻记麻辣烫', NULL, 'MERCHANT', 1),
(15, '13900001001', '$2b$10$9OJlrG0XPy5XeLpU/ijPxuhlneROc6IvAuEk4E5TM9JzKc.45XjYa', '好味多超市', NULL, 'MERCHANT', 1);

-- =====================================================================
-- 2. user_address 收货地址表（M01/M06）—— 浩然、梓萱各 1 条默认地址
-- =====================================================================
INSERT IGNORE INTO `user_address` (`id`, `user_id`, `receiver_name`, `receiver_phone`, `detail`, `default_flag`) VALUES
(4, 11, '浩然', '13800003333', '东区宿舍 5 栋 209', 1),
(5, 12, '梓萱', '13800004444', '西区宿舍 6 栋 403', 1);

-- =====================================================================
-- 3. merchant_apply 商家入驻申请表（M02）—— 5~10 均已通过
-- =====================================================================
INSERT IGNORE INTO `merchant_apply` (`id`, `apply_no`, `merchant_user_id`, `shop_name`, `shop_address`, `shop_category`, `contact_name`, `contact_phone`, `description`, `audit_status`) VALUES
(5, 'AP2026121500005', 8, '兰州牛肉面', '大学城美食街 3 号', 'MEAL', '马建军', '13900005555', '正宗兰州牛肉面，汤鲜面劲', 'APPROVED'),
(6, 'AP2026121500006', 9, '疯狂炸鸡', '北门小吃街 21 号', 'FAST_FOOD', '王大明', '13900006666', '现炸鸡腿堡与鸡翅，出餐快', 'APPROVED'),
(7, 'AP2026121500007', 10, '果语鲜茶', '南门广场 B2 座一层', 'DRINK', '刘洋', '13900007777', '当季水果现调鲜果茶', 'APPROVED'),
(8, 'AP2026121600008', 13, '张姐煎饼', '北门小吃街 5 号', 'FAST_FOOD', '张秀英', '13900008888', '杂粮煎饼现摊现卖，早餐必备', 'APPROVED'),
(9, 'AP2026121600009', 14, '喻记麻辣烫', '大学城美食街 20 号', 'MEAL', '喻志强', '13900009999', '自选麻辣烫，汤底可调', 'APPROVED'),
(10, 'AP2026121600010', 15, '好味多超市', '南门商业广场 A6', 'FRUIT', '黄家明', '13900001001', '休闲零食与当季水果', 'APPROVED');

-- =====================================================================
-- 4. merchant_cert 商家资质图片表（M02）—— 每申请 2 项资质
-- =====================================================================
INSERT IGNORE INTO `merchant_cert` (`id`, `apply_id`, `cert_type`, `cert_url`) VALUES
(9, 5, 'LICENSE', '/uploads/apply/AP2026121500005/license.jpg'),
(10, 5, 'FOOD_CERT', '/uploads/apply/AP2026121500005/food_cert.jpg'),
(11, 6, 'LICENSE', '/uploads/apply/AP2026121500006/license.jpg'),
(12, 6, 'FOOD_CERT', '/uploads/apply/AP2026121500006/food_cert.jpg'),
(13, 7, 'LICENSE', '/uploads/apply/AP2026121500007/license.jpg'),
(14, 7, 'FOOD_CERT', '/uploads/apply/AP2026121500007/food_cert.jpg'),
(15, 8, 'LICENSE', '/uploads/apply/AP2026121600008/license.jpg'),
(16, 8, 'FOOD_CERT', '/uploads/apply/AP2026121600008/food_cert.jpg'),
(17, 9, 'LICENSE', '/uploads/apply/AP2026121600009/license.jpg'),
(18, 9, 'FOOD_CERT', '/uploads/apply/AP2026121600009/food_cert.jpg'),
(19, 10, 'LICENSE', '/uploads/apply/AP2026121600010/license.jpg'),
(20, 10, 'FOOD_CERT', '/uploads/apply/AP2026121600010/food_cert.jpg');

-- =====================================================================
-- 5. audit_record 审核记录表（M02/M09）—— 管理员 1 审核通过
-- =====================================================================
INSERT IGNORE INTO `audit_record` (`id`, `target_type`, `target_id`, `operator_id`, `action`, `remark`) VALUES
(4, 'SHOP_APPLY', 5, 1, 'APPROVE', '资质齐全，通过'),
(5, 'SHOP_APPLY', 6, 1, 'APPROVE', '资质齐全，通过'),
(6, 'SHOP_APPLY', 7, 1, 'APPROVE', '资质齐全，通过'),
(7, 'SHOP_APPLY', 8, 1, 'APPROVE', '资质齐全，通过'),
(8, 'SHOP_APPLY', 9, 1, 'APPROVE', '资质齐全，通过'),
(9, 'SHOP_APPLY', 10, 1, 'APPROVE', '资质齐全，通过');

-- =====================================================================
-- 6. shop 店铺表（M03）—— 补充 6 家已审核营业店铺（id 4-9）
-- =====================================================================
INSERT IGNORE INTO `shop` (`id`, `merchant_user_id`, `name`, `logo`, `description`, `category`, `zone`, `address`, `contact_phone`, `min_price`, `delivery_fee`, `delivery_range`, `notices`, `estimated_delivery_min`, `license_url`, `food_cert_url`, `business_status`, `audit_status`, `open_time`, `close_time`, `month_sales`, `overall_rating`, `status`) VALUES
(4, 8, '兰州牛肉面', '/uploads/shop/4/logo.jpg', '现拉现煮，汤鲜面劲', 'MEAL', 'SCHOOL_TOWN', '大学城美食街 3 号', '13900005555', 1000, 150, '校园 2 公里内', '新店开业，满 30 减 5', 20, '/uploads/shop/4/license.jpg', '/uploads/shop/4/food_cert.jpg', 1, 'APPROVED', '09:30:00', '21:30:00', 145, 4.6, 1),
(5, 9, '疯狂炸鸡', '/uploads/shop/5/logo.jpg', '现炸鸡腿堡与整只鸡翅', 'FAST_FOOD', 'NORTH_GATE', '北门小吃街 21 号', '13900006666', 1200, 200, '校园 2 公里内', '下午茶时段炸鸡买一送一', 25, '/uploads/shop/5/license.jpg', '/uploads/shop/5/food_cert.jpg', 1, 'APPROVED', '10:00:00', '23:00:00', 88, 4.3, 1),
(6, 10, '果语鲜茶', '/uploads/shop/6/logo.jpg', '当季水果现调茶饮', 'DRINK', 'SOUTH_GATE', '南门广场 B2 座一层', '13900007777', 900, 100, '校园 1.5 公里内', '水果茶第二杯 8 折', 20, '/uploads/shop/6/license.jpg', '/uploads/shop/6/food_cert.jpg', 1, 'APPROVED', '10:00:00', '22:00:00', 203, 4.4, 1),
(7, 13, '张姐煎饼', '/uploads/shop/7/logo.jpg', '杂粮煎饼现摊现卖', 'FAST_FOOD', 'NORTH_GATE', '北门小吃街 5 号', '13900008888', 800, 100, '校园 1 公里内', '早餐时段免配送费', 15, '/uploads/shop/7/license.jpg', '/uploads/shop/7/food_cert.jpg', 1, 'APPROVED', '06:30:00', '19:30:00', 168, 4.4, 1),
(8, 14, '喻记麻辣烫', '/uploads/shop/8/logo.jpg', '自选麻辣烫，按斤计价', 'MEAL', 'SCHOOL_TOWN', '大学城美食街 20 号', '13900009999', 1200, 150, '校园 2 公里内', '微辣/中辣/香辣汤底自选', 30, '/uploads/shop/8/license.jpg', '/uploads/shop/8/food_cert.jpg', 1, 'APPROVED', '10:00:00', '22:30:00', 132, 4.5, 1),
(9, 15, '好味多超市', '/uploads/shop/9/logo.jpg', '休闲零食与当季水果', 'FRUIT', 'SOUTH_GATE', '南门商业广场 A6', '13900001001', 900, 200, '校园 3 公里内', '零食满 39 减 5', 25, '/uploads/shop/9/license.jpg', '/uploads/shop/9/food_cert.jpg', 1, 'APPROVED', '08:00:00', '22:00:00', 206, 4.1, 1);

-- =====================================================================
-- 7. menu_category 菜品分类表（M04）
-- =====================================================================
INSERT IGNORE INTO `menu_category` (`id`, `shop_id`, `name`, `sort_order`) VALUES
(7, 4, '招牌面食', 1),
(8, 4, '小食凉菜', 2),
(9, 5, '人气炸鸡', 1),
(10, 5, '小食饮品', 2),
(11, 6, '鲜果茶', 1),
(12, 6, '特调果饮', 2),
(13, 7, '招牌煎饼', 1),
(14, 7, '粥饮品', 2),
(15, 8, '自选食材', 1),
(16, 8, '主食加料', 2),
(17, 9, '当季水果', 1),
(18, 9, '休闲零食', 2);

-- =====================================================================
-- 8. dish 菜品表（M04）—— 价格单位「分」，追加 13~39 共 27 道
-- =====================================================================
INSERT IGNORE INTO `dish` (`id`, `shop_id`, `category_id`, `name`, `image`, `price`, `description`, `tag`, `stock`, `status`, `month_sales`) VALUES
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
(24, 6, 12, '芒果椰椰', '/uploads/dish/d24.jpg', 1800, '芒果+西米+椰汁', '冰', NULL, 1, 38),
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
-- 9. cart_item 购物车表（M06）
-- =====================================================================
INSERT IGNORE INTO `cart_item` (`id`, `user_id`, `shop_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`) VALUES
(4, 11, 5, 18, '香辣鸡腿堡', '/uploads/dish/d18.jpg', 1580, 1),
(5, 11, 5, 20, '黄金鸡块', '/uploads/dish/d20.jpg', 1200, 1),
(6, 12, 4, 13, '兰州牛肉面', '/uploads/dish/d13.jpg', 1600, 2),
(7, 11, 7, 26, '原味杂粮煎饼', '/uploads/dish/d26.jpg', 600, 2),
(8, 11, 7, 28, '现磨豆浆', '/uploads/dish/d28.jpg', 350, 1),
(9, 12, 8, 31, '自选麻辣烫（大份）', '/uploads/dish/d31.jpg', 2200, 1),
(10, 12, 8, 33, '方便面加面', '/uploads/dish/d33.jpg', 300, 1);

-- =====================================================================
-- 10. orders 订单表（M06/M07）—— 追加订单 7~11
--     金额校验：total_amount = dish_amount + delivery_fee
--     订单号：yyyyMMddHHmmssSSS + 4 位随机（21 位）
-- =====================================================================
INSERT IGNORE INTO `orders` (`id`, `order_no`, `user_id`, `shop_id`, `receiver_name`, `receiver_phone`, `receiver_address`, `remark`, `delivery_type`, `dish_amount`, `delivery_fee`, `total_amount`, `status`, `version`, `pay_time`, `accept_time`, `estimated_time`, `cancel_reason`, `create_time`) VALUES
-- 订单7：已完成 COMPLETED（用户2 / 店4 / 红烧牛肉面x1 + 酱卤蛋x2 = 2000+400=2400 + 150 = 2550）—— 已评价
(7, '202612151130000070007', 2, 4, '阿豪', '13800001111', '东区宿舍 3 栋 502', '面要筋道一点', 'SELF_DELIVERY', 2400, 150, 2550, 'COMPLETED', 0, '2026-12-15 11:45:00', '2026-12-15 11:46:00', '2026-12-15 12:10:00', NULL, '2026-12-15 11:30:00'),
-- 订单8：配送中 DELIVERING（用户11 / 店5 / 鸡腿堡+鸡块+可乐 = 1580+1200+500=3280 + 200 = 3480）
(8, '202612151500000080008', 11, 5, '浩然', '13800003333', '东区宿舍 5 栋 209', NULL, 'SELF_DELIVERY', 3280, 200, 3480, 'DELIVERING', 0, '2026-12-15 15:10:00', '2026-12-15 15:11:00', '2026-12-15 15:35:00', NULL, '2026-12-15 15:00:00'),
-- 订单9：待接单 PENDING_ACCEPT（用户12 / 店4 / 兰州牛肉面x2 = 3200 + 150 = 3350）
(9, '202612151600000090009', 12, 4, '梓萱', '13800004444', '西区宿舍 6 栋 403', '晚点再送', 'SELF_DELIVERY', 3200, 150, 3350, 'PENDING_ACCEPT', 0, '2026-12-15 16:05:00', NULL, '2026-12-15 16:30:00', NULL, '2026-12-15 16:00:00'),
-- 订单10：已完成 COMPLETED（用户11 / 店7 / 双拼煎饼+豆浆 = 850+350=1200 + 100 = 1300）
(10, '202612160800000011001', 11, 7, '浩然', '13800003333', '东区宿舍 5 栋 209', NULL, 'SELF_DELIVERY', 1200, 100, 1300, 'COMPLETED', 0, '2026-12-16 08:20:00', '2026-12-16 08:21:00', '2026-12-16 08:36:00', NULL, '2026-12-16 08:00:00'),
-- 订单11：已完成 COMPLETED（用户12 / 店8 / 麻辣烫大份+加面 = 2200+300=2500 + 150 = 2650）
(11, '202612161200000011001', 12, 8, '梓萱', '13800004444', '西区宿舍 6 栋 403', '要中辣', 'SELF_DELIVERY', 2500, 150, 2650, 'COMPLETED', 0, '2026-12-16 12:20:00', '2026-12-16 12:21:00', '2026-12-16 12:55:00', NULL, '2026-12-16 12:00:00');

-- =====================================================================
-- 11. order_item 订单明细快照表（M07）—— Σsubtotal 与 orders.dish_amount 一致
-- =====================================================================
INSERT IGNORE INTO `order_item` (`id`, `order_id`, `dish_id`, `dish_name`, `dish_image`, `dish_price`, `quantity`, `subtotal`) VALUES
(9, 7, 14, '红烧牛肉面', '/uploads/dish/d14.jpg', 2000, 1, 2000),
(10, 7, 17, '酱卤蛋', '/uploads/dish/d17.jpg', 200, 2, 400),
(11, 8, 18, '香辣鸡腿堡', '/uploads/dish/d18.jpg', 1580, 1, 1580),
(12, 8, 20, '黄金鸡块', '/uploads/dish/d20.jpg', 1200, 1, 1200),
(13, 8, 21, '冰爽可乐', '/uploads/dish/d21.jpg', 500, 1, 500),
(14, 9, 13, '兰州牛肉面', '/uploads/dish/d13.jpg', 1600, 2, 3200),
(15, 10, 25, '里脊双拼煎饼', '/uploads/dish/d25.jpg', 850, 1, 850),
(16, 10, 28, '现磨豆浆', '/uploads/dish/d28.jpg', 350, 1, 350),
(17, 11, 31, '自选麻辣烫（大份）', '/uploads/dish/d31.jpg', 2200, 1, 2200),
(18, 11, 33, '方便面加面', '/uploads/dish/d33.jpg', 300, 1, 300);

-- =====================================================================
-- 12. order_status_log 订单状态日志表（M07）—— 全链路留痕（action 枚举对应文档）
-- =====================================================================
INSERT IGNORE INTO `order_status_log` (`id`, `order_id`, `from_status`, `to_status`, `action`, `operator_type`, `operator_id`, `remark`, `create_time`) VALUES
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
(29, 9, 'PENDING_PAYMENT', 'PENDING_ACCEPT', 'PAY_SUCCESS', 'USER', 12, '模拟支付成功', '2026-12-15 16:05:00'),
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
-- 13. payment_record 支付记录表（M06）
-- =====================================================================
INSERT IGNORE INTO `payment_record` (`id`, `payment_no`, `order_id`, `order_no`, `user_id`, `amount`, `channel`, `status`, `pay_time`, `create_time`) VALUES
(6, 'PAY20261215114500006', 7, '202612151130000070007', 2, 2550, 'MOCK', 'SUCCESS', '2026-12-15 11:45:00', '2026-12-15 11:45:00'),
(7, 'PAY20261215151000007', 8, '202612151500000080008', 11, 3480, 'MOCK', 'SUCCESS', '2026-12-15 15:10:00', '2026-12-15 15:10:00'),
(8, 'PAY20261215160500008', 9, '202612151600000090009', 12, 3350, 'MOCK', 'SUCCESS', '2026-12-15 16:05:00', '2026-12-15 16:05:00'),
(9, 'PAY20261216082000009', 10, '202612160800000011001', 11, 1300, 'MOCK', 'SUCCESS', '2026-12-16 08:20:00', '2026-12-16 08:20:00'),
(10, 'PAY20261216122000010', 11, '202612161200000011001', 12, 2650, 'MOCK', 'SUCCESS', '2026-12-16 12:20:00', '2026-12-16 12:20:00');

-- =====================================================================
-- 14. review 订单评价表（M08）—— 订单7、11 一单一评
-- =====================================================================
INSERT IGNORE INTO `review` (`id`, `order_id`, `user_id`, `shop_id`, `rating`, `content`) VALUES
(2, 7, 2, 4, 5, '牛肉面汤头很鲜，配送也快，下次还会回购！'),
(3, 11, 12, 8, 4, '麻辣烫汤底很足，自选方便，就是高峰期出餐稍微慢了点。');

-- =====================================================================
-- 追加完成：15 用户 / 5 地址 / 10 申请 / 9 店铺 / 18 分类 / 39 菜品 /
-- 10 购物车项 / 11 订单 / 18 订单明细 / 39 状态日志 / 10 支付 / 3 评价 / 1 投诉
-- 执行后学生端首页营业商家 = 9 家
-- =====================================================================