package com.xiaojiaoyin.easynote.data

import android.content.Context
import com.xiaojiaoyin.easynote.data.db.AppDatabase
import com.xiaojiaoyin.easynote.data.repository.MemoRepository
import com.xiaojiaoyin.easynote.data.DataManager
import io.noties.markwon.Markwon
import io.noties.markwon.SoftBreakAddsNewLinePlugin
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.ext.tasklist.TaskListPlugin

/**
 * 手工依赖图单例（小脚印系标准路径，不用 Hilt）：Application.onCreate 里 init，
 * Widget/Receiver 等非 Compose 入口同样直取。
 */
object AppGraph {
    @Volatile
    private var initialized = false

    lateinit var memoRepository: MemoRepository
        private set

    lateinit var dataManager: DataManager
        private set

    /** 全局唯一 Markwon（时间线卡片与详情页共用，含表格/任务列表/删除线插件） */
    lateinit var markwon: Markwon
        private set

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val db = AppDatabase.get(context)
            memoRepository = MemoRepository(db)
            dataManager = DataManager(context.applicationContext, memoRepository)
            markwon = Markwon.builder(context)
                .usePlugin(SoftBreakAddsNewLinePlugin.create()) // 单回车即换行（随手记习惯，flomo 同款）
                .usePlugin(TablePlugin.create(context))
                .usePlugin(TaskListPlugin.create(context))
                .usePlugin(StrikethroughPlugin.create())
                .build()
            initialized = true
        }
    }
}
