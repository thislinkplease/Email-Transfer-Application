package com.example.emailtransferapplication.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attachments")
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uidl: String,              // khóa FK “mềm” trỏ tới EmailEntity.uidl
    val filename: String,
    val mimeType: String?,
    val storedPath: String         // đường dẫn file đã lưu trong app
)
