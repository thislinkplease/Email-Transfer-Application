package com.example.emailtransferapplication.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context


@Dao
interface EmailDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EmailEntity>)

    @Query("""
        SELECT * FROM emails
        ORDER BY (sent IS NULL) ASC,  -- có sent trước, NULL sau
                 sent DESC,           -- mới nhất theo sent
                 rowid DESC           -- cùng sent thì bản ghi mới insert đứng trước
        LIMIT :limit
    """)
    suspend fun latest(limit: Int = 50): List<EmailEntity>

    @Query("""
        SELECT * FROM emails
        ORDER BY (sent IS NULL) ASC,
                 sent DESC,
                 rowid DESC
        LIMIT :limit
    """)
    fun latestFlow(limit: Int = 50): kotlinx.coroutines.flow.Flow<List<EmailEntity>>

    @Query("SELECT * FROM emails WHERE uidl = :uidl LIMIT 1")
    fun findByUidl(uidl: String): kotlinx.coroutines.flow.Flow<EmailEntity?>
}


@Dao
interface AttachmentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AttachmentEntity>)

    @Query("SELECT * FROM attachments WHERE uidl = :uidl")
    fun forEmailFlow(uidl: String): kotlinx.coroutines.flow.Flow<List<AttachmentEntity>>

//    @Query("SELECT * FROM attachments WHERE uidl = :uidl")
//    suspend fun forEmail(uidl: String): List<AttachmentEntity>
}

@Database(
    entities = [EmailEntity::class, AttachmentEntity::class],
    version = 2, exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun emailDao(): EmailDao
    abstract fun attachmentDao(): AttachmentDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mail.db"
                )
                    // Demo/sample: cho phép phá DB khi đổi schema
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
    }
}