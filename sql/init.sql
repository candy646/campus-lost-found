-- ============================================================
-- 校园失物招领平台 数据库初始化脚本
-- 适用：MySQL 8.x（utf8mb4）
-- 使用：mysql -u root -p < sql/init.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS campus_lost_found
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE campus_lost_found;

DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS claim;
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
    enabled    TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '账号是否可用，1 启用 / 0 已禁用',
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
    contact     VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
    status      VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PUBLISHED/RETURNED/REJECTED',
    audit_by    VARCHAR(32)  DEFAULT NULL COMMENT '最近一次审核的管理员用户名',
    audit_at    DATETIME     DEFAULT NULL COMMENT '最近一次审核时间',
    reject_reason VARCHAR(200) DEFAULT NULL COMMENT '驳回或下架理由',
    claimant_id BIGINT       DEFAULT NULL COMMENT '认领通过后记录的认领人',
    ledger_no   VARCHAR(32)  DEFAULT NULL COMMENT '失物入库编号（台账）',
    storage_place VARCHAR(120) DEFAULT NULL COMMENT '存放位置',
    outbound_note VARCHAR(200) DEFAULT NULL COMMENT '出库去向',
    return_at   DATETIME     DEFAULT NULL COMMENT '归还时间',
    return_by   VARCHAR(32)  DEFAULT NULL COMMENT '归还经办人',
    return_note VARCHAR(200) DEFAULT NULL COMMENT '归还备注',
    view_count  INT          DEFAULT 0 COMMENT '浏览量',
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_type_status (type, status),
    KEY idx_category (category_id),
    KEY idx_user (user_id),
    CONSTRAINT fk_item_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_item_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT fk_item_claimant FOREIGN KEY (claimant_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '失物招领信息表';

-- ---------- 留言表 ----------
CREATE TABLE message (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    item_id      BIGINT       NOT NULL COMMENT '所属信息',
    from_user_id BIGINT       NOT NULL COMMENT '留言用户',
    content      VARCHAR(500) NOT NULL COMMENT '留言内容',
    created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '审核状态：PENDING 待审核 / PUBLISHED 已通过 / REJECTED 已驳回',
    audit_by     VARCHAR(32)  DEFAULT NULL COMMENT '审核该留言的管理员用户名',
    audit_at     DATETIME     DEFAULT NULL COMMENT '审核时间',
    reject_reason VARCHAR(200) DEFAULT NULL COMMENT '驳回理由',
    PRIMARY KEY (id),
    KEY idx_item (item_id),
    KEY idx_status (status),
    CONSTRAINT fk_message_item FOREIGN KEY (item_id) REFERENCES item (id) ON DELETE CASCADE,
    CONSTRAINT fk_message_user FOREIGN KEY (from_user_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '留言表';

-- ---------- 认领申请表 ----------
CREATE TABLE claim (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    item_id       BIGINT       NOT NULL COMMENT '认领的信息',
    applicant_id  BIGINT       NOT NULL COMMENT '申请人',
    features      VARCHAR(500) NOT NULL COMMENT '认领人描述的物品特征',
    lost_place    VARCHAR(120) DEFAULT NULL COMMENT '丢失地点',
    lost_time     DATETIME     DEFAULT NULL COMMENT '丢失时间',
    contact       VARCHAR(30)  DEFAULT NULL COMMENT '联系方式',
    evidence_url  VARCHAR(255) DEFAULT NULL COMMENT '凭证照片地址',
    status        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待核验 / APPROVED 已通过 / REJECTED 已驳回',
    created_at    DATETIME     DEFAULT CURRENT_TIMESTAMP,
    handled_by    VARCHAR(32)  DEFAULT NULL COMMENT '核验人用户名',
    handled_at    DATETIME     DEFAULT NULL COMMENT '核验时间',
    reject_reason VARCHAR(200) DEFAULT NULL COMMENT '驳回理由',
    PRIMARY KEY (id),
    KEY idx_claim_item (item_id),
    KEY idx_claim_applicant (applicant_id),
    KEY idx_claim_status (status),
    CONSTRAINT fk_claim_item FOREIGN KEY (item_id) REFERENCES item (id) ON DELETE CASCADE,
    CONSTRAINT fk_claim_user FOREIGN KEY (applicant_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '认领申请表';

-- ---------- 站内通知表 ----------
CREATE TABLE notification (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL COMMENT '接收人',
    type       VARCHAR(32)  DEFAULT NULL COMMENT 'AUDIT 审核结果 / AUDIT_TASK 待审任务 / MESSAGE 留言 / CLAIM 认领',
    title      VARCHAR(100) DEFAULT NULL COMMENT '通知标题',
    content    VARCHAR(500) DEFAULT NULL COMMENT '通知内容',
    link       VARCHAR(120) DEFAULT NULL COMMENT '跳转路由，例如 /item/2',
    is_read    TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '0 未读 / 1 已读',
    created_at DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_notify_user (user_id, is_read),
    CONSTRAINT fk_notify_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内通知表';

-- ---------- 收藏表 ----------
CREATE TABLE favorite (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL COMMENT '收藏人',
    item_id    BIGINT   NOT NULL COMMENT '被收藏的信息',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_fav_user_item (user_id, item_id),
    KEY idx_fav_item (item_id),
    CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
    CONSTRAINT fk_fav_item FOREIGN KEY (item_id) REFERENCES item (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '收藏表';

-- ---------- 违规举报表 ----------
CREATE TABLE report (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    item_id     BIGINT       NOT NULL COMMENT '被举报的信息',
    reporter_id BIGINT       NOT NULL COMMENT '举报人',
    reason      VARCHAR(300) NOT NULL COMMENT '举报原因',
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待处理 / HANDLED 已下架 / IGNORED 已忽略',
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    handled_by  VARCHAR(32)  DEFAULT NULL COMMENT '处理人用户名',
    handled_at  DATETIME     DEFAULT NULL COMMENT '处理时间',
    handle_note VARCHAR(200) DEFAULT NULL COMMENT '处理说明',
    PRIMARY KEY (id),
    KEY idx_report_item (item_id),
    KEY idx_report_status (status),
    CONSTRAINT fk_report_item FOREIGN KEY (item_id) REFERENCES item (id) ON DELETE CASCADE,
    CONSTRAINT fk_report_user FOREIGN KEY (reporter_id) REFERENCES sys_user (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '违规举报表';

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

INSERT INTO item (id, user_id, category_id, type, title, description, location, happen_time, image_url, contact, status, view_count, created_at) VALUES
(2, 3, 2, 'FOUND', '华为 FreeBuds 无线耳机',
 '捡到一副华为 FreeBuds 无线耳机，蓝色椭圆充电盒，盒面印有 HUAWEI 字样，盒身有轻微磨痕，已交至图书馆前台，请描述特征后认领。',
 '图书馆四楼自习区', DATE_SUB(NOW(), INTERVAL 1 DAY), '/uploads/seed/earphone.jpg', '13887654321', 'PUBLISHED', 41, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(4, 3, 4, 'FOUND', '《软件工程》教材',
 '《软件工程 原理、方法与项目实践》（代红、张美娜、黄政主编，人民邮电出版社），封面是堆叠鹅卵石的风景图，已放在第一教学楼值班室，可凭姓名认领。',
 '第一教学楼 305 教室', DATE_SUB(NOW(), INTERVAL 2 DAY), '/uploads/seed/book.jpg', '0871-63862145', 'PUBLISHED', 12, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 4, 5, 'LOST', '蓝色保温杯',
 '500ml 蓝色不锈钢保温杯，杯身有轻微划痕，杯盖为黑色，杯身贴有一张卡通贴纸。',
 '学生活动中心一楼', DATE_SUB(NOW(), INTERVAL 3 DAY), '/uploads/seed/bottle.jpg', '13678781234', 'PUBLISHED', 9, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(6, 3, 5, 'FOUND', '蓝色双肩背包',
 '深蓝色双肩包，前袋有卡通小熊布贴，包内有两本课本、一把雨伞和一个笔记本，已交至图书馆一楼服务台。',
 '图书馆一楼大厅', DATE_SUB(NOW(), INTERVAL 3 DAY), '/uploads/seed/bag.jpg', '0871-63860987', 'PUBLISHED', 33, DATE_SUB(NOW(), INTERVAL 3 DAY)),
(8, 4, 2, 'FOUND', 'ThinkPlus 金属 U 盘',
 'ThinkPlus 黑色金属 U 盘，正面有一条红色装饰条，配黑色皮质钥匙扣保护套和金属环，已交至实验中心 A302。',
 '计算机实验室 A302', DATE_SUB(NOW(), INTERVAL 4 DAY), '/uploads/seed/usb.jpg', '15087112233', 'PUBLISHED', 21, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(9, 4, 2, 'LOST', '白色充电宝（小米 20000mAh）',
 '白色小米移动电源，正面印有 MI 标志，磨砂金属外壳，机身有细小划痕，可能落在教室后排插座旁。',
 '第二教学楼 402 教室', DATE_SUB(NOW(), INTERVAL 5 HOUR), '/uploads/seed/powerbank.jpg', '13708714567', 'PUBLISHED', 0, DATE_SUB(NOW(), INTERVAL 5 HOUR)),
(10, 3, 3, 'FOUND', '宿舍钥匙（已归还）',
 '在宿管室门口捡到一串钥匙，已联系到失主并归还。',
 '六号宿舍楼一楼', DATE_SUB(NOW(), INTERVAL 6 DAY), '/uploads/seed/keys.jpg', '15987123344', 'RETURNED', 15, DATE_SUB(NOW(), INTERVAL 6 DAY));

INSERT INTO message (item_id, from_user_id, content, created_at, status) VALUES
(2, 4, '请问耳机盒上有没有刻字？我的那副盒盖内侧有名字缩写。', DATE_SUB(NOW(), INTERVAL 18 HOUR), 'PUBLISHED'),
(2, 4, '请问这副耳机还在图书馆前台吗？我下午可以过去认领。', DATE_SUB(NOW(), INTERVAL 2 HOUR), 'PENDING');

-- 认领样例：宿舍钥匙已由张同学认领通过，耳机有一条待核验的认领申请
UPDATE item SET claimant_id = 2 WHERE id = 10;

INSERT INTO claim (item_id, applicant_id, features, lost_place, lost_time, contact, status, created_at, handled_by, handled_at) VALUES
(10, 2, '钥匙串一共三把钥匙，挂着一个棕色小熊挂件，还带蓝色宿舍门禁卡套。',
 '六号宿舍楼 412', DATE_SUB(NOW(), INTERVAL 6 DAY), '13800000001', 'APPROVED',
 DATE_SUB(NOW(), INTERVAL 5 DAY), 'admin', DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 2, '耳机是白色的，充电盒盖内侧用记号笔写过我的学号后四位 2159，左耳塞有一处划痕。',
 '图书馆四楼自习区', DATE_SUB(NOW(), INTERVAL 1 DAY), '13800000001', 'PENDING',
 DATE_SUB(NOW(), INTERVAL 3 HOUR), NULL, NULL);
