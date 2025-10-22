package com.example.emailtransferapplication.mail

import com.example.emailtransferapplication.data.db.EmailEntity
import com.example.emailtransferapplication.data.db.AttachmentEntity
import jakarta.mail.*
import jakarta.mail.internet.MimeMultipart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Properties

data class Pop3Config(
    val host: String,
    val port: Int = 995,
    val username: String,
    val password: String
)

data class PopFetchResult(
    val emails: List<EmailEntity>,
    val attachments: List<AttachmentEntity>
)

suspend fun fetchNewViaPop3(
    cfg: Pop3Config,
    uidStore: File,
    attachmentRoot: File
): PopFetchResult = withContext(Dispatchers.IO) {
    val props = Properties().apply {
        put("mail.pop3s.host", cfg.host)
        put("mail.pop3s.port", cfg.port.toString())
        put("mail.pop3s.ssl.enable", "true")
    }

    val session = Session.getInstance(props, object : Authenticator() {
        override fun getPasswordAuthentication() =
            PasswordAuthentication(cfg.username, cfg.password)
    })

    if (!uidStore.exists()) uidStore.parentFile?.mkdirs()
    if (!attachmentRoot.exists()) attachmentRoot.mkdirs()

    val seen = if (uidStore.exists()) uidStore.readLines().toMutableSet() else mutableSetOf<String>()
    val newSeen = seen.toMutableSet()

    val outEmails = mutableListOf<EmailEntity>()
    val outAtts = mutableListOf<AttachmentEntity>()

    val store = session.getStore("pop3s").apply { connect(cfg.host, cfg.username, cfg.password) }
    val folder = store.getFolder("INBOX").apply { open(Folder.READ_ONLY) }

    val messages = folder.messages
    val pf = folder as? com.sun.mail.pop3.POP3Folder
    val fp = FetchProfile().apply {
        add(UIDFolder.FetchProfileItem.UID)
        add(FetchProfile.Item.ENVELOPE)
        add(FetchProfile.Item.CONTENT_INFO)
    }
    folder.fetch(messages, fp)

    fun extractPreview(p: Part): String? = when (val c = p.content) {
        is String -> c.take(200)
        is MimeMultipart -> {
            var preview: String? = null
            for (i in 0 until c.count) {
                val got = extractPreview(c.getBodyPart(i))
                if (!got.isNullOrBlank()) { preview = got; break }
            }
            preview
        }
        else -> null
    }

    fun saveAttachments(uidl: String, part: Part) {
        when (val c = part.content) {
            is MimeMultipart -> {
                for (i in 0 until c.count) saveAttachments(uidl, c.getBodyPart(i))
            }
            is String -> Unit // nothing
            else -> {
                val disp = part.disposition
                if (disp != null && disp.equals(Part.ATTACHMENT, true)) {
                    val filename = part.fileName ?: "attachment"
                    val dir = File(attachmentRoot, uidl).apply { mkdirs() }
                    val dest = File(dir, filename)
                    part.inputStream.use { input -> dest.outputStream().use { input.copyTo(it) } }
                    outAtts += AttachmentEntity(
                        uidl = uidl,
                        filename = filename,
                        mimeType = part.contentType,
                        storedPath = dest.absolutePath
                    )
                }
            }
        }
    }

    for (m in messages) {
        val uid = pf?.getUID(m) ?: m.messageNumber.toString()
        if (uid in seen) continue

        outEmails += EmailEntity(
            uidl = uid,
            fromAddr = m.from?.firstOrNull()?.toString(),
            subject = m.subject,
            sent = m.sentDate?.time,
            preview = extractPreview(m as Part)
        )
        saveAttachments(uid, m as Part)
        newSeen += uid
    }

    folder.close(false); store.close()
    uidStore.writeText(newSeen.joinToString("\n"))

    PopFetchResult(outEmails, outAtts)
}
