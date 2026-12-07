package com.xiaojiaoyin.easynote.data

import android.content.Context
import android.os.Environment
import android.widget.Toast
import com.xiaojiaoyin.easynote.domain.MemoParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 数据管理（M7）：Markdown 导出 + JSON 全量备份。
 * 落盘位置：/sdcard/EasyNote/{export,backup}/（独立文件夹，卸载不丢）。
 */
class DataManager(
    private val context: Context,
    private val repo: com.xiaojiaoyin.easynote.data.repository.MemoRepository,
) {

    private fun exportDir(): File {
        val base = if (Environment.isExternalStorageManager()) {
            File(Environment.getExternalStorageDirectory(), "EasyNote/export")
        } else {
            File(context.getExternalFilesDir(null), "export") // 回落：应用外部专属目录
        }
        base.mkdirs()
        return base
    }

    private fun backupDir(): File {
        val base = if (Environment.isExternalStorageManager()) {
            File(Environment.getExternalStorageDirectory(), "EasyNote/backup")
        } else {
            File(context.getExternalFilesDir(null), "backup")
        }
        base.mkdirs()
        return base
    }

    /** 全量导出为单个 Markdown 文件（每条笔记以 ## 时间戳 + --- 分隔） */
    suspend fun exportMarkdown(): File = withContext(Dispatchers.IO) {
        val memos = repo.allMemosForExport() // 含回收站？导出全部（含已删除，导出即完整备份）
        val sb = StringBuilder()
        sb.append("# EasyNote 导出\n\n")
        sb.append("> 导出时间：${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(java.util.Date())}\n")
        sb.append("> 共 ${memos.size} 条笔记\n\n")
        memos.forEach { m ->
            val time = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA).format(java.util.Date(m.createdAt))
            val tags = MemoParser.parseTags(m.content)
            sb.append("---\n\n")
            sb.append("## $time\n\n")
            if (tags.isNotEmpty()) sb.append(tags.joinToString(" ") { "#$it" }).append("\n\n")
            sb.append(m.content).append("\n\n")
        }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.CHINA).format(java.util.Date())
        val file = File(exportDir(), "EasyNote_导出_$stamp.md")
        file.writeText(sb.toString())
        notify(context, "已导出 ${memos.size} 条 → ${file.absolutePath}")
        file
    }

    /** JSON 全量备份（含回收站；可直接恢复的完整结构） */
    suspend fun backupJson(): File = withContext(Dispatchers.IO) {
        val memos = repo.allMemosForExport()
        val arr = JSONArray()
        memos.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("content", m.content)
                    .put("createdAt", m.createdAt)
                    .put("updatedAt", m.updatedAt)
                    .put("viewCount", m.viewCount)
                    .put("pinned", m.pinned)
                    .put("deletedAt", m.deletedAt ?: JSONObject.NULL)
                    .put("tags", JSONArray(MemoParser.parseTags(m.content))),
            )
        }
        val root = JSONObject()
            .put("app", "EasyNote")
            .put("version", 1)
            .put("exportedAt", System.currentTimeMillis())
            .put("count", memos.size)
            .put("memos", arr)
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmm", java.util.Locale.CHINA).format(java.util.Date())
        val file = File(backupDir(), "EasyNote_backup_$stamp.json")
        file.writeText(root.toString(2))
        notify(context, "已备份 ${memos.size} 条 → ${file.absolutePath}")
        file
    }

    private fun notify(context: Context, msg: String) {
        android.os.Handler(context.mainLooper).post {
            android.widget.Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
}
