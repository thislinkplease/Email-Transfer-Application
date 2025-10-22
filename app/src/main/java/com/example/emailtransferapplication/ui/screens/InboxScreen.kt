package com.example.emailtransferapplication.ui.screens

import androidx.compose.runtime.*
import androidx.lifecycle.*
import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Divider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.emailtransferapplication.data.db.AppDatabase
import com.example.emailtransferapplication.data.db.EmailEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.emailtransferapplication.mail.Pop3Config
import com.example.emailtransferapplication.mail.fetchNewViaPop3
import com.example.emailtransferapplication.util.CredentialsStore
import kotlinx.coroutines.launch
import java.io.File


@Composable
fun InboxScreen(onOpen: (String) -> Unit) {
    val app = LocalContext.current.applicationContext as Application
    val vm: InboxVM = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return InboxVM(app) as T
            }
        }
    )
    val items by vm.items.collectAsState(emptyList())

    // Hiển thị danh sách email
    LazyColumn {
        items(items, key = { it.uidl }) { m ->
            ListItem(
                headlineContent = { Text(m.subject ?: "(no subject)") },
                supportingContent = { Text(m.preview ?: "") },
                overlineContent = { Text(m.fromAddr ?: "") },
                modifier = Modifier.clickable { onOpen(m.uidl) }
            )
            Divider()
        }
    }
}

class InboxVM(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).emailDao()
    private val _items = MutableStateFlow<List<EmailEntity>>(emptyList())
    val items: StateFlow<List<EmailEntity>> = _items

    init {
        viewModelScope.launch {
            // dùng Flow để auto refresh
            dao.latestFlow(50).collect { _items.value = it }
        }
        syncEmailsAutomatically()
    }

    private fun syncEmailsAutomatically() {
        viewModelScope.launch {
            val creds = CredentialsStore(getApplication())
            val popUser = creds.popUser ?: return@launch
            val popPass = creds.popPass ?: return@launch

            val filesDir = getApplication<Application>().filesDir
            val uidStore = File(filesDir, "pop/uidl_seen.txt")
            val attRoot = File(filesDir, "attachments")

            while (true) {
                try {
                    val result = fetchNewViaPop3(
                        Pop3Config("pop.gmail.com", 995, popUser, popPass),
                        uidStore,
                        attRoot
                    )
                    if (result.emails.isNotEmpty()) {
                        val db = AppDatabase.get(getApplication())
                        db.emailDao().upsertAll(result.emails)
                        db.attachmentDao().insertAll(result.attachments)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                kotlinx.coroutines.delay(15_000)
            }
        }
    }
}
