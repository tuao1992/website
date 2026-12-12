package com.weldrite.app.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

/**
 * Hands off to other apps: dialler, WhatsApp, email, maps, browser, share sheet and PDF
 * viewers. Each returns false when no installed app can handle the request.
 */
object ExternalActions {

    fun dial(context: Context, phone: String): Boolean =
        launch(context, Intent(Intent.ACTION_DIAL, "tel:$phone".toUri()))

    /** wa.me opens WhatsApp when installed and WhatsApp Web otherwise. */
    fun whatsApp(context: Context, number: String, text: String): Boolean =
        launch(context, Intent(Intent.ACTION_VIEW, "https://wa.me/$number?text=${Uri.encode(text)}".toUri()))

    fun email(context: Context, to: String, subject: String, body: String): Boolean {
        val uri = "mailto:$to?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}".toUri()
        return launch(context, Intent(Intent.ACTION_SENDTO, uri))
    }

    fun openMap(context: Context, latitude: Double, longitude: Double, label: String): Boolean {
        val geo = "geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})".toUri()
        return launch(context, Intent(Intent.ACTION_VIEW, geo)) ||
            openUrl(context, "https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
    }

    fun openUrl(context: Context, url: String): Boolean = launch(context, Intent(Intent.ACTION_VIEW, url.toUri()))

    fun share(context: Context, text: String, subject: String? = null): Boolean {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
        }
        return launch(context, Intent.createChooser(send, null))
    }

    fun openPdf(context: Context, file: File): Boolean = launch(
        context,
        Intent(Intent.ACTION_VIEW).setDataAndType(contentUri(context, file), "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
    )

    fun sharePdf(context: Context, file: File, title: String): Boolean {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, contentUri(context, file))
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return launch(context, Intent.createChooser(send, title))
    }

    /** The system page for this app's notifications (app info on Android 7.x). */
    fun openNotificationSettings(context: Context): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
        }
        return launch(context, intent)
    }

    private fun contentUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)

    private fun launch(context: Context, intent: Intent): Boolean = try {
        if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
