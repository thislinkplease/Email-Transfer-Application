package com.example.emailtransferapplication.ui.screens

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emailtransferapplication.data.db.AppDatabase
import com.example.emailtransferapplication.data.db.AttachmentEntity
import com.example.emailtransferapplication.data.db.EmailEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun EmailDetailScreen(uidl: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val appCtx = ctx.applicationContext
    val vm: EmailDetailVM = viewModel(
        key = "EmailDetailVM:$uidl",
        factory = remember(uidl, appCtx) {
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    @Suppress("UNCHECKED_CAST")
                    return EmailDetailVM(uidl, appCtx) as T
                }
            }
        }
    )

    val mail by vm.email.collectAsState(null)
    val atts by vm.attachments.collectAsState(emptyList())
    var info by remember { mutableStateOf("") }

    val scroll = rememberScrollState()

    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(scroll)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Back") }
        }
        Spacer(Modifier.height(8.dp))
        if (mail == null) {
            Text("Email not found")
        } else {
            Text(mail?.subject ?: "(no subject)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("From: ${mail?.fromAddr ?: "(unknown)"}", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text(mail?.preview ?: "")

            if (atts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Attachment:", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                LazyColumn {
                    items(atts) { a ->
                        AttachmentRow(
                            att = a,
                            onSave = {
                                val (ok, msg) = saveToDownloads(ctx, File(a.storedPath), a.filename, a.mimeType)
                                info = msg
                            },
                            onOpen = {
                                openFile(ctx, File(a.storedPath), a.mimeType)
                            }
                        )
                        Divider()
                    }
                }
            }
        }
        if (info.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(info, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AttachmentRow(att: AttachmentEntity, onSave: () -> Unit, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text(att.filename)
            Text(att.mimeType ?: "application/octet-stream", style = MaterialTheme.typography.bodySmall)
        }
        Row {
            TextButton(onClick = onOpen) { Text("Open") }
            Spacer(Modifier.width(8.dp))
            Button(onClick = onSave) { Text("Save to download") }
        }
    }
}

class EmailDetailVM(private val uidl: String, private val appContext: android.content.Context)
    : ViewModel() {

    private val db = AppDatabase.get(appContext)
    private val _email = MutableStateFlow<EmailEntity?>(null)
    val email: StateFlow<EmailEntity?> = _email

    private val _attachments = MutableStateFlow<List<AttachmentEntity>>(emptyList())
    val attachments: StateFlow<List<AttachmentEntity>> = _attachments

    init {
        viewModelScope.launch {
            // Dùng Flow để tự động cập nhật khi có thay đổi về email
            db.emailDao().findByUidl(uidl).collect { _email.value = it }
        }
        viewModelScope.launch {
            db.attachmentDao().forEmailFlow(uidl).collect { _attachments.value = it }
        }
    }
}

/** Mở tệp bằng app khác (viewer) */
private fun openFile(ctx: Context, file: File, mime: String?) {
    val uri = androidx.core.content.FileProvider.getUriForFile(
        ctx, ctx.packageName + ".fileprovider", file
    )
    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime ?: "*/*")
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    ctx.startActivity(intent)
}

/** Sao chép tệp sang thư mục Downloads qua MediaStore (không cần WRITE_EXTERNAL_STORAGE) */
@SuppressLint("NewApi")
private fun saveToDownloads(ctx: Context, src: File, displayName: String, mime: String?): Pair<Boolean,String> {
    return try {
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime ?: "application/octet-stream")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val resolver = ctx.contentResolver
        val uri = resolver.insert(collection, values) ?: return false to "Can not create download folder"
        resolver.openOutputStream(uri)?.use { out ->
            src.inputStream().use { it.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear(); values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true to "Saved to download: $displayName"
    } catch (e: Exception) {
        false to "Saving error: ${e.message}"
    }
}
