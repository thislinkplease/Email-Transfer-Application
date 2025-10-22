package com.example.emailtransferapplication.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey


@Entity(tableName = "emails")
data class EmailEntity(
    @PrimaryKey val uidl: String,
    val fromAddr: String?,
    val subject: String?,
    val sent: Long?,
    val preview: String?
)