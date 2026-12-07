package com.xiaojiaoyin.easynote.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.xiaojiaoyin.easynote.data.db.dao.MemoDao
import com.xiaojiaoyin.easynote.data.db.dao.MemoLinkDao
import com.xiaojiaoyin.easynote.data.db.dao.MemoTagCrossDao
import com.xiaojiaoyin.easynote.data.db.dao.TagDao
import com.xiaojiaoyin.easynote.data.db.entity.MemoEntity
import com.xiaojiaoyin.easynote.data.db.entity.MemoLinkEntity
import com.xiaojiaoyin.easynote.data.db.entity.MemoTagCross
import com.xiaojiaoyin.easynote.data.db.entity.TagEntity

/**
 * EasyNote 数据库。v1 起步；后续版本变更沿小脚印系约定：逐版本手写 MIGRATION_X_Y
 * 放本 companion 并 addMigrations 链式注册，每个迁移带中文 KDoc。
 */
@Database(
    entities = [MemoEntity::class, TagEntity::class, MemoTagCross::class, MemoLinkEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun memoDao(): MemoDao
    abstract fun tagDao(): TagDao
    abstract fun memoTagCrossDao(): MemoTagCrossDao
    abstract fun memoLinkDao(): MemoLinkDao

    companion object {
        const val DB_NAME = "easynote.db"

        /** v1 → v2：软删除（memos 加 deletedAt 列，全部置 null=正常） */
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE memos ADD COLUMN deletedAt INTEGER DEFAULT NULL")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }

        /** 备份恢复后重启进程用（小脚印系约定） */
        fun closeForRestore() {
            instance?.close()
            instance = null
        }
    }
}
