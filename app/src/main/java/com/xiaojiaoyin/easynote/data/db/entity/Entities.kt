package com.xiaojiaoyin.easynote.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 笔记主表。时间一律 epoch millis（墨待/小脚印系约定，Repository 统一盖章）。
 * viewCount/lastViewedAt 驱动「最常访问」统计；wordCount 保存时算好，统计页免全文扫描。
 */
@Entity(
    tableName = "memos",
    indices = [
        Index("createdAt"),
        Index("updatedAt"),
        Index("viewCount"),
        Index("pinned"),
    ],
)
data class MemoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,            // Markdown 源文
    val wordCount: Int = 0,         // 保存时计算（字符数口径：去除 Markdown 标记前的纯长度）
    val createdAt: Long,
    val updatedAt: Long,
    val lastViewedAt: Long? = null, // null = 从未打开详情
    val viewCount: Int = 0,
    val pinned: Boolean = false,
    // v2：软删除（null=正常；非 null=进入回收站的时间戳）
    val deletedAt: Long? = null,
)

/** 标签表：由保存时解析 content 中的 #标签 自动生成 */
@Entity(
    tableName = "tags",
    indices = [Index(value = ["name"], unique = true)],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,               // 不含 # 前缀，支持「父/子」层级名
    val createdAt: Long,
)

/** 笔记-标签 多对多交叉表（墨待模式：复合主键，软关联 + 索引） */
@Entity(
    tableName = "memo_tag_cross",
    primaryKeys = ["memoId", "tagId"],
    indices = [Index("memoId"), Index("tagId")],
)
data class MemoTagCross(
    val memoId: Long,
    val tagId: Long,
)

/** 双链：from 笔记引用了 to 笔记（保存时解析 [[链接]]） */
@Entity(
    tableName = "memo_links",
    indices = [Index("fromId"), Index("toId")],
)
data class MemoLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromId: Long,
    val toId: Long,
)
