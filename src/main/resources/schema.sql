-- 时光胶囊数据库结构
-- 注意：SQLite不支持BOOLEAN类型，使用INTEGER(0/1)代替

-- 1. 时光胶囊表
CREATE TABLE IF NOT EXISTS capsules (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    content TEXT NOT NULL,
    image_path TEXT,
    unlock_time DATETIME NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    is_unlocked INTEGER DEFAULT 0, -- 0 = false, 1 = true
    sender_phone TEXT NOT NULL,
    recipient_phone TEXT,
    share_token TEXT UNIQUE,
    is_public INTEGER DEFAULT 0 -- 0 = false, 1 = true
);

-- 2. 短信邀请表（根据实体类修正字段名）
CREATE TABLE IF NOT EXISTS sms_invitations (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    capsule_id INTEGER NOT NULL,
    sender_phone TEXT NOT NULL,
    recipient_phone TEXT NOT NULL, -- 修正为recipient_phone
    invite_token TEXT UNIQUE NOT NULL,
    status TEXT DEFAULT 'PENDING',
    message_content TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NOT NULL,
    accepted_at DATETIME,
    FOREIGN KEY (capsule_id) REFERENCES capsules(id) ON DELETE CASCADE
);

-- 3. 用户表（手机号登录版本）
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    phone TEXT UNIQUE NOT NULL,
    nickname TEXT,
    avatar_url TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 4. 用户绑定表（用于绑定手机号和其他标识）
CREATE TABLE IF NOT EXISTS user_bindings (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    contact TEXT NOT NULL,
    openid TEXT,
    user_id INTEGER,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS invitations (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    capsule_id INTEGER NOT NULL,
    recipient_phone TEXT NOT NULL,  -- 添加新字段
    invite_token TEXT UNIQUE NOT NULL,
    status TEXT DEFAULT 'PENDING',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NOT NULL,
    FOREIGN KEY (capsule_id) REFERENCES capsules(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_capsules_created ON capsules(created_at);
CREATE INDEX IF NOT EXISTS idx_capsules_unlock ON capsules(unlock_time);
CREATE INDEX IF NOT EXISTS idx_capsules_unlocked ON capsules(is_unlocked);
CREATE INDEX IF NOT EXISTS idx_capsules_sender ON capsules(sender_phone);
CREATE INDEX IF NOT EXISTS idx_capsules_recipient ON capsules(recipient_phone);
CREATE INDEX IF NOT EXISTS idx_capsules_share ON capsules(share_token);
CREATE INDEX IF NOT EXISTS idx_capsules_public ON capsules(is_public);

CREATE INDEX IF NOT EXISTS idx_sms_invitations_token ON sms_invitations(invite_token);
CREATE INDEX IF NOT EXISTS idx_sms_invitations_sender ON sms_invitations(sender_phone);
CREATE INDEX IF NOT EXISTS idx_sms_invitations_recipient ON sms_invitations(recipient_phone);
CREATE INDEX IF NOT EXISTS idx_sms_invitations_status ON sms_invitations(status);
CREATE INDEX IF NOT EXISTS idx_sms_invitations_expires ON sms_invitations(expires_at);
CREATE INDEX IF NOT EXISTS idx_sms_invitations_capsule ON sms_invitations(capsule_id);

CREATE INDEX IF NOT EXISTS idx_users_phone ON users(phone);

CREATE INDEX IF NOT EXISTS idx_user_bindings_contact ON user_bindings(contact);
CREATE INDEX IF NOT EXISTS idx_user_bindings_openid ON user_bindings(openid);

-- 修正索引以匹配新的字段名
CREATE INDEX IF NOT EXISTS idx_invitations_token ON invitations(invite_token);
CREATE INDEX IF NOT EXISTS idx_invitations_phone ON invitations(recipient_phone); -- 修正索引名
CREATE INDEX IF NOT EXISTS idx_invitations_status ON invitations(status);
CREATE INDEX IF NOT EXISTS idx_invitations_expires ON invitations(expires_at);
CREATE INDEX IF NOT EXISTS idx_invitations_capsule ON invitations(capsule_id);



-- 验证表结构
SELECT '数据库初始化完成' AS status;