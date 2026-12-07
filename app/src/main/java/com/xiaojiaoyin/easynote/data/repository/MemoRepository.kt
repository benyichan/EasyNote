package com.xiaojiaoyin.easynote.data.repository

import androidx.room.withTransaction
import com.xiaojiaoyin.easynote.data.db.AppDatabase
import com.xiaojiaoyin.easynote.data.db.entity.MemoEntity
import com.xiaojiaoyin.easynote.data.db.entity.MemoLinkEntity
import com.xiaojiaoyin.easynote.data.db.entity.MemoTagCross
import com.xiaojiaoyin.easynote.data.db.entity.TagEntity
import com.xiaojiaoyin.easynote.domain.MemoParser
import kotlinx.coroutines.flow.Flow

/**
 * 笔记仓储：DAO 薄封装 + 业务联动（保存时解析标签/双链并事务重建关联，墨待系模式）。
 * 时间戳统一由 Repository 盖章，Entity 默认值不参与时间语义。
 */
class MemoRepository(private val db: AppDatabase) {

    private val memoDao = db.memoDao()
    private val tagDao = db.tagDao()
    private val crossDao = db.memoTagCrossDao()
    private val linkDao = db.memoLinkDao()

    fun observeFeed(): Flow<List<MemoEntity>> = memoDao.observeAll()

    fun observeTrashed(): Flow<List<MemoEntity>> = memoDao.observeTrashed()

    fun observeById(id: Long): Flow<MemoEntity?> = memoDao.observeById(id)

    fun observeTagsWithCount() = tagDao.observeAllWithCount()

    fun observeBacklinks(memoId: Long) = linkDao.observeBacklinks(memoId)

    suspend fun getById(id: Long): MemoEntity? = memoDao.getById(id)

    /** 新建一条笔记：解析标签/双链 → upsert tags → 事务写 memo + 关联 */
    suspend fun create(content: String, now: Long): Long {
        val memo = MemoEntity(
            content = content,
            wordCount = MemoParser.charCount(content),
            createdAt = now,
            updatedAt = now,
        )
        val tagNames = MemoParser.parseTags(content)
        val linkNames = MemoParser.parseLinkTargets(content)
        return db.withTransaction {
            val memoId = memoDao.insert(memo)
            applyRelations(memoId, tagNames, linkNames, now)
            memoId
        }
    }

    /** 编辑既有笔记：更新内容 + 重建关联 */
    suspend fun update(memoId: Long, newContent: String, now: Long) {
        val existing = memoDao.getById(memoId) ?: return
        val updated = existing.copy(
            content = newContent,
            wordCount = MemoParser.charCount(newContent),
            updatedAt = now,
        )
        val tagNames = MemoParser.parseTags(newContent)
        val linkNames = MemoParser.parseLinkTargets(newContent)
        db.withTransaction {
            memoDao.update(updated)
            applyRelations(memoId, tagNames, linkNames, now)
        }
    }

    suspend fun delete(memoId: Long) {
        db.withTransaction {
            crossDao.deleteByMemo(memoId)
            linkDao.deleteByFrom(memoId)
            memoDao.delete(memoId)
            tagDao.pruneOrphans()
        }
    }

    /** 软删除 → 回收站（同时解除关联，恢复时由用户手动重建或保留内容即可） */
    suspend fun trash(memoId: Long, now: Long) {
        db.withTransaction {
            crossDao.deleteByMemo(memoId)
            linkDao.deleteByFrom(memoId)
            memoDao.setDeleted(memoId, now, now)
            tagDao.pruneOrphans()
        }
    }

    /** 从回收站恢复（回到时间线） */
    suspend fun restore(memoId: Long, now: Long) {
        val m = memoDao.getById(memoId) ?: return
        db.withTransaction {
            memoDao.update(m.copy(deletedAt = null, updatedAt = now))
            // 重新解析标签/双链（软删除时已清）
            val tagNames = MemoParser.parseTags(m.content)
            val linkNames = MemoParser.parseLinkTargets(m.content)
            applyRelations(memoId, tagNames, linkNames, now)
        }
    }

    /** 彻底删除（回收站内） */
    suspend fun deleteHard(memoId: Long) = delete(memoId)

    /** 详情页打开：访问计数 +1（「最常访问」数据源） */
    suspend fun recordView(memoId: Long, now: Long) = memoDao.recordView(memoId, now)

    /** 随机回顾：最久未访问样本中随机取一条 */
    suspend fun pickRandomForReview(sampleSize: Int = 20): MemoEntity? =
        memoDao.leastRecentlyViewed(sampleSize).randomOrNull()

    /** 最常访问（响应式 Flow，M5 统计页） */
    fun topViewedFlow(): Flow<List<MemoEntity>> = memoDao.observeTopViewed(10)

    /** 内容关键词全文搜索 */
    suspend fun searchByContent(keyword: String) = memoDao.searchByContent(keyword)

    /** 按标签名筛选（内存量级直接走交叉表查询） */
    suspend fun memosByTagName(name: String): List<MemoEntity> {
        val tag = tagDao.getByName(name) ?: return emptyList()
        return crossDao.memosByTag(tag.id)
    }

    /** 统计：总篇数 / 总字符数 */
    suspend fun statsCount(): Int = memoDao.count()
    suspend fun statsTotalWords(): Long = memoDao.totalWordCount()

    /** 抽屉：全部 createdAt（摘要 + 热力图共用一次取数） */
    suspend fun allCreatedAt(): List<Long> = memoDao.allCreatedAt()

    /** 抽屉统计（响应式）：数据变化自动刷新 */
    fun observeAllCreatedAt(): Flow<List<Long>> = memoDao.observeAllCreatedAt()
    fun observeTotalWordCount(): Flow<Long> = memoDao.observeTotalWordCount()
    fun observeTagCount(): Flow<Int> = tagDao.observeCount()

    /** 抽屉：全部字符数 */
    suspend fun totalWordCount(): Long = memoDao.totalWordCount()

    /** 抽屉标签总数 */
    suspend fun tagCount(): Int = tagDao.count()

    /** 导出/备份：全部笔记（含回收站） */
    suspend fun allMemosForExport() = memoDao.allForExport()

    /** 解析标签/双链并重建关联（须在事务内调用） */
    private suspend fun applyRelations(memoId: Long, tagNames: List<String>, linkNames: List<String>, now: Long) {
        // 标签：不存在则建，重建交叉
        crossDao.deleteByMemo(memoId)
        val tagIds = tagNames.map { name ->
            val existing = tagDao.getByName(name)
            existing?.id ?: tagDao.insert(TagEntity(name = name, createdAt = now)).takeIf { it != -1L }
                ?: tagDao.getByName(name)?.id
        }.filterNotNull()
        if (tagIds.isNotEmpty()) {
            crossDao.insertAll(tagIds.map { MemoTagCross(memoId, it) })
        }
        // 双链：宽松匹配（忽略大小写/前缀），见 MemoParser.matchLinkTarget
        linkDao.deleteByFrom(memoId)
        if (linkNames.isNotEmpty()) {
            val candidates = memoDao.allIdAndContent().map { it.id to firstLineOf(it.content) }
            val targets = linkNames.mapNotNull { name ->
                MemoParser.matchLinkTarget(name, candidates.filter { it.first != memoId })
            }.distinct()
            if (targets.isNotEmpty()) {
                linkDao.insertAll(targets.map { MemoLinkEntity(fromId = memoId, toId = it) })
            }
        }
    }

    private fun firstLineOf(content: String): String =
        content.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
}
