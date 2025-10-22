package com.example.emailtransferapplication.mail

import jakarta.activation.DataHandler
import jakarta.mail.*
import jakarta.mail.internet.*
import jakarta.mail.util.ByteArrayDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties

data class SmtpConfig(
    val host: String,
    val port: Int = 587,
    val username: String,
    val password: String,
    val requireStartTls: Boolean = true
)

data class AttachmentData(
    val filename: String,
    val bytes: ByteArray,
    val mimeType: String? = null
)

suspend fun sendEmail(
    cfg: SmtpConfig,
    from: String,
    to: List<String>,
    subject: String,
    textBody: String,
    htmlBody: String? = null,
    attachments: List<AttachmentData> = emptyList()
) = withContext(Dispatchers.IO) {
    val props = Properties().apply {
        put("mail.smtp.host", cfg.host)
        put("mail.smtp.port", cfg.port.toString())
        put("mail.smtp.auth", "true")
        put("mail.smtp.starttls.enable", "true")
        put("mail.smtp.starttls.required", cfg.requireStartTls.toString())
    }

    val session = Session.getInstance(props, object : Authenticator() {
        override fun getPasswordAuthentication() =
            PasswordAuthentication(cfg.username, cfg.password)
    })

    val msg = MimeMessage(session).apply {
        setFrom(InternetAddress(from))
        setRecipients(Message.RecipientType.TO, to.joinToString(","))
        setSubject(subject, "UTF-8")
    }

    // alternative: text + html
    val alt = MimeMultipart("alternative").apply {
        addBodyPart(MimeBodyPart().apply { setText(textBody, "UTF-8") })
        htmlBody?.let {
            addBodyPart(MimeBodyPart().apply {
                setContent(it, "text/html; charset=UTF-8")
            })
        }
    }
    val altBody = MimeBodyPart().apply { setContent(alt) }

    // mixed: alternative + attachments
    val mixed = MimeMultipart("mixed").apply {
        addBodyPart(altBody) // giữ nguyên alternative (text/html) ở trên

        attachments.forEach { att ->
            val bodyPart = MimeBodyPart()

            // Tạo DataSource đúng chuẩn Jakarta từ byte[]
            val ds = ByteArrayDataSource(
                att.bytes,
                att.mimeType ?: "application/octet-stream"
            )

            bodyPart.dataHandler = DataHandler(ds)
            bodyPart.fileName = att.filename
            bodyPart.disposition = Part.ATTACHMENT

            addBodyPart(bodyPart)
        }
    }
    msg.setContent(mixed)
    Transport.send(msg)
}
