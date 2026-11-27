package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Base64
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.Complaint
import com.example.data.model.ComplaintUpdate
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(ts.toDate())
}

fun encodeUriToCompressedBase64(context: Context, uri: Uri, maxDim: Int = 480): Pair<String, String>? {
    return try {
        val stream = context.contentResolver.openInputStream(uri) ?: return null
        val original = BitmapFactory.decodeStream(stream)
        stream.close()
        if (original == null) return null

        val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val w = (original.width * ratio).toInt().coerceAtLeast(1)
        val h = (original.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(original, w, h, true)

        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 70, baos)
        val bytes = baos.toByteArray()
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment.jpg"
        name to encoded
    } catch (_: Exception) {
        null
    }
}

fun decodeBase64ToBitmap(base64: String?): Bitmap? {
    if (base64.isNullOrBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

fun buildComplaintsCsv(complaints: List<Complaint>): String {
    fun esc(v: String): String = "\"${v.replace("\"", "\"\"")}\""
    val header = "TrackingID,Title,Category,Department,AssignedDepartment,Building,FloorOrRoom,Priority,Status,Student,Anonymous,NoticedAt,CreatedAt"
    val rows = complaints.map { c ->
        listOf(
            esc(c.trackingCode),
            esc(c.title),
            esc(c.category),
            esc(c.department),
            esc(c.assignedDepartment),
            esc(c.building),
            esc(c.floorOrRoom),
            esc(c.priority),
            esc(c.status),
            esc(c.studentName),
            esc(c.anonymousReporting.toString()),
            esc(c.noticedAtText),
            esc(formatTimestamp(c.createdAt))
        ).joinToString(",")
    }
    return (listOf(header) + rows).joinToString("\n")
}

fun shareTextReport(context: Context, subject: String, content: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(intent, subject))
}

fun printComplaintSummary(context: Context, complaint: Complaint, updates: List<ComplaintUpdate>) {
    fun htmlEsc(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    val updatesHtml = if (updates.isEmpty()) {
        "<p>No updates recorded yet.</p>"
    } else {
        updates.joinToString("") { u ->
            "<div style='border-left:3px solid #0D9488;padding-left:10px;margin-bottom:8px;'>" +
                "<strong>${htmlEsc(u.authorName)} (${htmlEsc(u.authorRole)})</strong>" +
                (if (!u.statusChange.isNullOrBlank()) " &bull; <em>${htmlEsc(u.statusChange)}</em>" else "") +
                "<br/><small>${htmlEsc(formatTimestamp(u.createdAt))}</small>" +
                "<p style='margin:4px 0;'>${htmlEsc(u.message)}</p></div>"
        }
    }

    val html = """
        <html>
        <body style="font-family:sans-serif;padding:24px;color:#0F172A;">
            <h2 style="color:#0B2545;margin-bottom:4px;">Civic Pulse &mdash; Complaint Report</h2>
            <p style="color:#475569;margin-top:0;">Tracking ID: <strong>${htmlEsc(complaint.trackingCode)}</strong></p>
            <hr/>
            <h3>${htmlEsc(complaint.title)}</h3>
            <p><strong>Status:</strong> ${htmlEsc(complaint.status)} | <strong>Priority:</strong> ${htmlEsc(complaint.priority)}</p>
            <p><strong>Category:</strong> ${htmlEsc(complaint.category)}</p>
            <p><strong>Department:</strong> ${htmlEsc(complaint.department)} &rarr; <strong>Assigned:</strong> ${htmlEsc(complaint.assignedDepartment)}</p>
            <p><strong>Location:</strong> ${htmlEsc(complaint.building)}, ${htmlEsc(complaint.floorOrRoom)}</p>
            <p><strong>Noticed:</strong> ${htmlEsc(complaint.noticedAtText)} | <strong>Submitted:</strong> ${htmlEsc(formatTimestamp(complaint.createdAt))}</p>
            <p><strong>Reported By:</strong> ${htmlEsc(complaint.studentName)}</p>
            <h4>Description</h4>
            <p>${htmlEsc(complaint.description).replace("\n", "<br/>")}</p>
            ${if (!complaint.resolutionSummary.isNullOrBlank()) "<h4>Resolution Summary</h4><p>${htmlEsc(complaint.resolutionSummary)}</p>" else ""}
            <h4>Activity &amp; Status History</h4>
            $updatesHtml
            <hr/>
            <small style="color:#64748B;">Generated by Civic Pulse student portal prototype.</small>
        </body>
        </html>
    """.trimIndent()

    val webView = WebView(context)
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val adapter = webView.createPrintDocumentAdapter("Civic_Pulse_${complaint.trackingCode}")
            printManager.print("Complaint_${complaint.trackingCode}", adapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
}
