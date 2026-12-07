package com.xiaojiaoyin.easynote.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.xiaojiaoyin.easynote.data.db.entity.MemoEntity
import com.xiaojiaoyin.easynote.data.db.entity.MemoLinkEntity
import com.xiaojiaoyin.easynote.data.db.entity.MemoTagCross
import com.xiaojiaoyin.easynote.data.db.entity.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoDao {
    /** 时间线：只显示未删除 */
    @Query("SELECT * FROM memos WHERE deletedAt IS NULL ORDER BY pinned DESC, createdAt DESC")
    fun observeAll(): Flow<List<MemoEntity>>

    /** 回收站：只显示已删除 */
    @Query("SELECT * FROM memos WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrashed(): Flow<List<MemoEntity>>

    @Query("SELECT * FROM memos WHERE id = :id")
    suspend fun getById(id: Long): MemoEntity?

    @Query("SELECT * FROM memos WHERE id = :id")
    fun observeById(id: Long): Flow<MemoEntity?>

    /** 全文关键词（中文用 LIKE 扫描，个人量级足够；content 与标签名双通道在 Repository 拼） */
    @Query("SELECT * FROM memos WHERE content LIKE '%' || :keyword || '%' ORDER BY createdAt DESC")
    suspend fun searchByContent(keyword: String): List<MemoEntity>

    /** 元数据筛选：创建/修改日期区间（epoch millis 闭开区间） */
    @Query(
        "SELECT * FROM memos WHERE deletedAt IS NULL " +
            "AND (:createdFrom IS NULL OR createdAt >= :createdFrom) " +
            "AND (:createdTo IS NULL OR createdAt < :createdTo) " +
            "AND (:updatedFrom IS NULL OR updatedAt >= :updatedFrom) " +
            "AND (:updatedTo IS NULL OR updatedAt < :updatedTo) " +
            "ORDER BY createdAt DESC",
    )
    suspend fun searchByMeta(
        createdFrom: Long?,
        createdTo: Long?,
        updatedFrom: Long?,
        updatedTo: Long?,
    ): List<MemoEntity>

    /** 随机回顾：久未访问优先加权（按 lastViewedAt 升序 + 随机采样在 Repository 做） */
    @Query("SELECT * FROM memos WHERE deletedAt IS NULL ORDER BY lastViewedAt IS NOT NULL, lastViewedAt ASC LIMIT :sampleSize")
    suspend fun leastRecentlyViewed(sampleSize: Int): List<MemoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memo: MemoEntity): Long

    @Update
    suspend fun update(memo: MemoEntity)

    @Query("DELETE FROM memos WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE memos SET viewCount = viewCount + 1, lastViewedAt = :viewedAt WHERE id = :id")
    suspend fun recordView(id: Long, viewedAt: Long)

    @Query("SELECT COUNT(*) FROM memos WHERE deletedAt IS NULL")
    suspend fun count(): Int

    @Query("SELECT COALESCE(SUM(wordCount), 0) FROM memos WHERE deletedAt IS NULL")
    suspend fun totalWordCount(): Long

    /** 抽屉热力图/天数统计用：全部创建时间（个人量级一次性取出，Kotlin 侧聚合） */
    @Query("SELECT createdAt FROM memos WHERE deletedAt IS NULL")
    suspend fun allCreatedAt(): List<Long>

    /** 抽屉统计响应式版（数据变化自动刷新） */
    @Query("SELECT createdAt FROM memos WHERE deletedAt IS NULL")
    fun observeAllCreatedAt(): Flow<List<Long>>

    @Query("SELECT COALESCE(SUM(wordCount), 0) FROM memos WHERE deletedAt IS NULL")
    fun observeTotalWordCount(): Flow<Long>

    @Query("SELECT COUNT(*) FROM memos WHERE deletedAt IS NULL")
    fun observeCount(): Flow<Int>

    /** 最常访问 Top N（排除回收站） */
    @Query("SELECT * FROM memos WHERE deletedAt IS NULL AND viewCount > 0 ORDER BY viewCount DESC, lastViewedAt DESC LIMIT :limit")
    suspend fun topViewed(limit: Int): List<MemoEntity>

    /** 最常访问 Top N（响应式） */
    @Query("SELECT * FROM memos WHERE deletedAt IS NULL AND viewCount > 0 ORDER BY viewCount DESC, lastViewedAt DESC LIMIT :limit")
    fun observeTopViewed(limit: Int): Flow<List<MemoEntity>>

    /** 软删除 / 恢复 */
    @Query("UPDATE memos SET deletedAt = :deletedAt, updatedAt = :now WHERE id = :id")
    suspend fun setDeleted(id: Long, deletedAt: Long?, now: Long)

    /** 彻底删除（回收站） */
    @Query("DELETE FROM memos WHERE id = :id")
    suspend fun deleteHard(id: Long)

    /** 双链目标名 → 笔记 id（按首行等于目标名匹配，创建链时用） */
    @Query("SELECT id, content FROM memos WHERE deletedAt IS NULL")
    suspend fun allIdAndContent(): List<MemoBrief>

    /** 导出/备份用：全部笔记（含回收站，导出即完整） */
    @Query("SELECT * FROM memos ORDER BY createdAt DESC")
    suspend fun allForExport(): List<MemoEntity>
}

/** 仅 id + 内容的轻量投影 */
data class MemoBrief(
    val id: Long,
    val content: String,
)

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name")
    suspend fun getByName(name: String): TagEntity?

    @Query("SELECT COUNT(*) FROM tags")
    suspend fun count(): Int

    /** 抽屉统计响应式版 */
    @Query("SELECT COUNT(*) FROM tags")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: TagEntity): Long

    @Query(
        "SELECT t.*, COUNT(c.memoId) AS memoCount FROM tags t " +
            "JOIN memo_tag_cross c ON c.tagId = t.id GROUP BY t.id ORDER BY memoCount DESC",
    )
    fun observeAllWithCount(): Flow<List<TagWithCount>>

    @Query("DELETE FROM tags WHERE id NOT IN (SELECT DISTINCT tagId FROM memo_tag_cross)")
    suspend fun pruneOrphans()
}

/** 标签 + 使用计数（查询列与字段名对齐 Room 映射） */
data class TagWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val memoCount: Int,
)

@Dao
interface MemoTagCrossDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(crosses: List<MemoTagCross>)

    @Query("DELETE FROM memo_tag_cross WHERE memoId = :memoId")
    suspend fun deleteByMemo(memoId: Long)

    @Query("SELECT tagId FROM memo_tag_cross WHERE memoId = :memoId")
    suspend fun tagIdsForMemo(memoId: Long): List<Long>

    /** 按标签取笔记（suspend 一次性查询，供筛选/搜索组合） */
    @Query("SELECT m.* FROM memos m JOIN memo_tag_cross c ON c.memoId = m.id WHERE c.tagId = :tagId ORDER BY m.createdAt DESC")
    suspend fun memosByTag(tagId: Long): List<MemoEntity>

    /** 按标签取笔记（响应式，供标签页实时刷新） */
    @Query("SELECT m.* FROM memos m JOIN memo_tag_cross c ON c.memoId = m.id WHERE c.tagId = :tagId ORDER BY m.createdAt DESC")
    fun observeMemosByTag(tagId: Long): Flow<List<MemoEntity>>
}

@Dao
interface MemoLinkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(links: List<MemoLinkEntity>)

    @Query("DELETE FROM memo_links WHERE fromId = :memoId")
    suspend fun deleteByFrom(memoId: Long)

    /** 反向链接：哪些笔记引用了 toId 这条 */
    @Query("SELECT m.* FROM memos m JOIN memo_links l ON l.fromId = m.id WHERE l.toId = :memoId ORDER BY m.createdAt DESC")
    fun observeBacklinks(memoId: Long): Flow<List<MemoEntity>>

    @Query("SELECT toId FROM memo_links WHERE fromId = :memoId")
    suspend fun linkTargetsFor(memoId: Long): List<Long>
}
