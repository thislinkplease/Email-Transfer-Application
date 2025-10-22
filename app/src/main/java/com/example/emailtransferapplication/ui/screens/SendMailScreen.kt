package com.example.emailtransferapplication.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.emailtransferapplication.mail.AttachmentData
import com.example.emailtransferapplication.mail.SmtpConfig
import com.example.emailtransferapplication.mail.sendEmail
import com.example.emailtransferapplication.util.CredentialsStore
import kotlinx.coroutines.launch

@Composable
fun SendMailScreen(ctx: Context, creds: CredentialsStore) {
    val scope = rememberCoroutineScope()
    var to by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }

    val chosenUris = remember { mutableStateListOf<Uri>() }
    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris -> if (uris != null) chosenUris.addAll(uris) }
    )

    fun readAttachmentData(uri: Uri): AttachmentData? {
        return try {
            val cr = ctx.contentResolver
            val name = cr.query(uri, null, null, null, null)?.use { c ->
                val nameIdx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (c.moveToFirst() && nameIdx >= 0) c.getString(nameIdx) else "attachment"
            } ?: "attachment"
            val mime = cr.getType(uri)
            val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return null
            AttachmentData(filename = name, bytes = bytes, mimeType = mime)
        } catch (_: Exception) { null }
    }

    // Sử dụng LazyColumn cho tất cả các nội dung có thể cuộn, không sử dụng verticalScroll cho Column.
    Column(Modifier.padding(16.dp)) {
        Text("Send Email", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth().padding(8.dp))
        Spacer(Modifier.height(8.dp))

        // Các trường nhập liệu
        OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("To (split by ,)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Body (text)") }, minLines = 5, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))

        // Nút chọn đính kèm
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Button(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Choose attachments") }
        }
        Spacer(Modifier.height(8.dp))

        // Hiển thị các file đã chọn trong LazyColumn
        if (chosenUris.isNotEmpty()) {
            LazyColumn {
                items(chosenUris) { uri -> Text("• ${uri}") }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Nút gửi thư căn giữa
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Button(onClick = {
                scope.launch {
                    val smtpUser = creds.smtpUser ?: return@launch.also { info = "Chưa cấu hình SMTP" }
                    val smtpPass = creds.smtpPass ?: return@launch.also { info = "Chưa cấu hình SMTP" }
                    try {
                        val atts = chosenUris.mapNotNull { readAttachmentData(it) }
                        sendEmail(
                            cfg = SmtpConfig("smtp.gmail.com", 587, smtpUser, smtpPass),
                            from = smtpUser,
                            to = to.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                            subject = subject,
                            textBody = body,
                            attachments = atts
                        )
                        info = "Sent!"
                        chosenUris.clear()
                    } catch (e: Exception) {
                        info = "Error: ${e.message}"
                    }
                }
            }) { Text("Send") }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(info, style = MaterialTheme.typography.bodySmall)
        }
    }
}


