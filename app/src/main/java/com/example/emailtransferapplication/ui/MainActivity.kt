package com.example.emailtransferapplication.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.emailtransferapplication.ui.screens.EmailDetailScreen
import com.example.emailtransferapplication.ui.screens.InboxScreen
import com.example.emailtransferapplication.ui.screens.SendMailScreen
import com.example.emailtransferapplication.util.CredentialsStore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val ctx  = LocalContext.current
                val creds = remember { CredentialsStore(this) }
                // 3 tab: 0=Gửi thư, 1=Hộp thư, 2=Cấu hình
                var selectedTab by rememberSaveable { mutableStateOf(1) } // mở mặc định Hộp thư
                // UIDL đang mở (nếu có) trong tab Hộp thư
                var openedUidl by remember { mutableStateOf<String?>(null) }

                val tabs = listOf("Send Email", "Inbox", "Setting")

                Scaffold(
                    topBar = {
                        Column {
                            TopAppBar(
                                title = { Text("Email Transfer Application") }
                            )
                            TabRow(selectedTabIndex = selectedTab) {
                                tabs.forEachIndexed { i, label ->
                                    Tab(
                                        selected = selectedTab == i,
                                        onClick = {
                                            selectedTab = i
                                            // khi đổi tab khỏi Hộp thư thì thoát khỏi màn chi tiết
                                            if (i != 1) openedUidl = null
                                        },
                                        text = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> {
                                // TAB: GỬI THƯ
                                // Dùng màn có sẵn của bạn
                                SendMailScreen(ctx,creds)
                            }

                            1 -> {
                                // TAB: HỘP THƯ (nhận & xem)
                                Column(Modifier.fillMaxSize().padding(16.dp)) {
                                    // Nút "Đồng bộ POP3 ngay"
                                    SyncNowButton(ctx)

                                    Spacer(Modifier.height(12.dp))
                                    Divider()
                                    Spacer(Modifier.height(12.dp))

                                    if (openedUidl == null) {
                                        // Danh sách mail
                                        InboxScreen(onOpen = { uidl -> openedUidl = uidl })
                                    } else {
                                        // Chi tiết mail
                                        EmailDetailScreen(
                                            uidl = openedUidl!!,
                                            onBack = { openedUidl = null }
                                        )
                                    }
                                }
                            }

                            2 -> {
                                // TAB: CẤU HÌNH TÀI KHOẢN
                                Column(Modifier.fillMaxSize().padding(16.dp)) {
                                    Text(
                                        "Setting",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    AuthConfig(creds)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun AuthConfig(creds: CredentialsStore) {
    var smtpUser by remember { mutableStateOf(creds.smtpUser ?: "") }
    var smtpPass by remember { mutableStateOf(creds.smtpPass ?: "") }
    var popUser by remember { mutableStateOf(creds.popUser ?: "") }
    var popPass by remember { mutableStateOf(creds.popPass ?: "") }


    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OutlinedTextField(smtpUser, { smtpUser = it }, label = { Text("SMTP User (vd: you@gmail.com)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(smtpPass, { smtpPass = it }, label = { Text("SMTP App Password / Token") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(popUser, { popUser = it }, label = { Text("POP User (vd: you@gmail.com)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(popPass, { popPass = it }, label = { Text("POP App Password / Token") }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            creds.smtpUser = smtpUser
            creds.smtpPass = smtpPass
            creds.popUser = popUser
            creds.popPass = popPass
        }) { Text("Save config") }
    }
}


@Composable
private fun SyncNowButton(ctx: android.content.Context) {
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf("") }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(onClick = {
                scope.launch {
                    try {
                        // Gọi Worker 1 lần ngay
                        val req = androidx.work.OneTimeWorkRequestBuilder<com.example.emailtransferapplication.worker.PopSyncWorker>()
                            .setConstraints(
                                androidx.work.Constraints.Builder()
                                    .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                                    .build()
                            )
                            .build()
                        androidx.work.WorkManager.getInstance(ctx).enqueue(req)
                        info = "Sending synchronization request..."
                    } catch (e: Exception) {
                        info = "Error sync: ${e.message}"
                    }
                }
            }) { Text("Synchronization POP3") }

            Spacer(Modifier.height(8.dp))

            // Hiển thị thông báo nếu có
            if (info.isNotBlank()) {
                Text(info, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
