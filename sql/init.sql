-- ============================================================
-- 校园失物招领平台 数据库初始化脚本
-- 适用：MySQL 8.x（utf8mb4）
-- 使用：mysql -u root -p < sql/init.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS campus_lost_found
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE campus_lost_found;

DROP TABLE IF EXISTS message;
DROP TABLE IF EXISTS item;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS sys_user;

-- ---------- 用户表 ----------
CREATE TABLE sys_user (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username   VARCHAR(32)  NOT NULL COMMENT '登录用户名',
    password   VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    nickname   VARCHAR(32)  DEFAULT NULL COMMENT '昵称',
    phone      VARCHAR(16)  DEFAULT NULL COMMENT '手机号',
    role       VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT '角色 USER/ADMIN',
    created_at DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- ---------- 物品分类表 ----------
CREATE TABLE category (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(32) NOT NULL COMMENT '分类名称',
    sort_order INT         DEFAULT 0 COMMENT '排序',
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '物品分类表';

-- ---------- 失物/招领信息表 ----------
CREATE TABLE item (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL COMMENT '发布人',
    category_id BIGINT       NOT NULL COMMENT '分类',
    type        VARCHAR(16)  NOT NULL COMMENT 'LOST 失物 / FOUND 招领',
    title       VARCHAR(80)  NOT NULL COMMENT '物品名称',
    description TEXT COMMENT '详细描述',
    location    VARCHAR(120) DEFAULT NULL COMMENT '地点',
    happen_time DATETIME     DEFAULT NULL COMMENT '丢失/拾获时间',
    image_url   VARCHAR(255) DEFAULT NULL COMMENT '图片地址',
    status      VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PUBLISHED/RETURNED/REJECTED',
    view_count  INT          DEFAULT 0 COMMENT '浏览量',
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_type_status (type, status),
    KEY idx_category (category_id),
    KEY idx_user (user_id),
    CONSTRAINT fk_item_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_item_category FOREIGN KEY (category_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '失物招领信息表';

-- ---------- 留言表 ----------
CREATE TABLE message (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    item_id      BIGINT       NOT NULL COMMENT '所属信息',
    from_user_id BIGINT       NOT NULL COMMENT '留言用户',
    content      VARCHAR(500) NOT NULL COMMENT '留言内容',
    created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_item (item_id),
    CONSTRAINT fk_message_item FOREIGN KEY (item_id) REFERENCES item (id) ON DELETE CASCADE,
    CONSTRAINT fk_message_user FOREIGN KEY (from_user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '留言表';

-- ============================================================
-- 初始数据
-- 默认账号：admin / admin123（管理员）   zhangsan / 123456（学生）
-- ============================================================
INSERT INTO sys_user (id, username, password, nickname, phone, role) VALUES
(1, 'admin', '$2a$10$xzsUKWEJLwT9GOTwz5.gU.KKcD5mO9O3HnV7zjG92nLSlYooKjonW', '平台管理员', '13800000000', 'ADMIN'),
(2, 'zhangsan', '$2a$10$zs7KjQZC.Ld3aa0vi2Jk7.uJsYiSArjEgyGZ1u6j/abnkXaKItzE6', '张同学', '13800000001', 'USER'),
(3, 'lisi', '$2a$10$zs7KjQZC.Ld3aa0vi2Jk7.uJsYiSArjEgyGZ1u6j/abnkXaKItzE6', '李同学', '13800000002', 'USER'),
(4, 'wangwu', '$2a$10$zs7KjQZC.Ld3aa0vi2Jk7.uJsYiSArjEgyGZ1u6j/abnkXaKItzE6', '王同学', '13800000003', 'USER');

INSERT INTO category (id, name, sort_order) VALUES
(1, '证件', 1),
(2, '电子设备', 2),
(3, '钥匙', 3),
(4, '书籍', 4),
(5, '其他', 5);

INSERT INTO item (id, user_id, category_id, type, title, description, location, happen_time, image_url, status, view_count, created_at) VALUES
(2, 3, 2, 'FOUND', '华为 FreeBuds 无线耳机',
 '捡到一副华为 FreeBuds 无线耳机，蓝色椭圆充电盒，盒面印有 HUAWEI 字样，盒身有轻微磨痕，已交至图书馆前台，请描述特征后认领。',
 '图书馆四楼自习区', DATE_SUB(NOW(), INTERVAL 1 DAY), '/uploads/seed/earphone.jpg', 'PUBLISHED', 41, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, 3, 3, 'LOST', '宿舍钥匙（牛皮钥匙扣）',
 '一串钥匙，挂着牛皮钥匙扣、黄色葫芦形木柄和一个黑色钥匙，共三四把，钥匙圈上还系着一小片棕色牛皮，捡到请联系我。',
 '体育馆门口', DATE_SUB(NOW(), INTERVAL 2 DAY), '/uploads/seed/keys.jpg', 'PUBLISHED', 18, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 3, 4, 'FOUND', '《软件工程》教材',
 '《软件工程 原理、方法与项目实践》（代红、张美娜、黄政主编，人民邮电出版社），封面是堆叠鹅卵石的风景图，已放在第一教学楼值班室，可凭姓名认领。',
 '第一教学楼 305 教室', DATE_SUB(NOW(), INTERVAL 2 DAY), '/uploads/seed/book.jpg', 'PUBLISHED', 12, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 4, 5, 'LOST', '蓝色保温杯',
 '500ml 蓝色不锈钢保温杯，杯身有轻微划痕，杯盖为黑色，杯身贴有一张卡通贴纸。',
 '学生活动中心一楼', DATE_SUB(NOW(), INTERVAL 3 DAY), '/uploads/seed/bottle.jpg', 'PUBLISHED', 9, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(6, 3, 5, 'FOUND', '蓝色双肩背包',
 '深蓝色双肩包，前袋有卡通小熊布贴，包内有两本课本、一把雨伞和一个笔记本，已交至图书馆一楼服务台。',
 '图书馆一楼大厅', DATE_SUB(NOW(), INTERVAL 3 DAY), '/uploads/seed/bag.jpg', 'PUBLISHED', 33, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(7, 4, 5, 'LOST', '蓝色折叠雨伞（ZUODU）',
 '蓝色 ZUODU 三折自动伞，伞身用红色束带和灰白色绑带收拢，伞柄为蓝色带红色装饰，可能落在教学楼走廊。',
 '三号教学楼 B 座走廊', DATE_SUB(NOW(), INTERVAL 4 DAY), '/uploads/seed/umbrella.jpg', 'PUBLISHED', 7, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(8, 4, 2, 'FOUND', 'ThinkPlus 金属 U 盘',
 'ThinkPlus 黑色金属 U 盘，正面有一条红色装饰条，配黑色皮质钥匙扣保护套和金属环，已交至实验中心 A302。',
 '计算机实验室 A302', DATE_SUB(NOW(), INTERVAL 4 DAY), '/uploads/seed/usb.jpg', 'PUBLISHED', 21, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(9, 4, 2, 'LOST', '白色充电宝（小米 20000mAh）',
 '白色小米移动电源，正面印有 MI 标志，磨砂金属外壳，机身有细小划痕，可能落在教室后排插座旁。',
 '第二教学楼 402 教室', DATE_SUB(NOW(), INTERVAL 5 HOUR), '/uploads/seed/powerbank.jpg', 'PUBLISHED', 0, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(10, 3, 3, 'FOUND', '宿舍钥匙（已归还）',
 '在宿管室门口捡到一串钥匙，已联系到失主并归还。',
 '六号宿舍楼一楼', DATE_SUB(NOW(), INTERVAL 6 DAY), '/uploads/seed/keys.jpg', 'RETURNED', 15, DATE_SUB(NOW(), INTERVAL 6 DAY));

INSERT INTO message (item_id, from_user_id, content, created_at) VALUES
(2, 4, '请问耳机盒上有没有刻字？我的那副盒盖内侧有名字缩写。', DATE_SUB(NOW(), INTERVAL 18 HOUR));
