package com.weldrite.app.notifications

import android.annotation.SuppressLint
import android.net.Uri
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.weldrite.app.R
import com.weldrite.app.WeldriteApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Receives Weldrite announcements (new launches, brochures, offers). Send a "link" data field
 * such as weldrite://product/<slug>, weldrite://group/<slug> or weldrite://downloads to open
 * that screen when the notification is tapped.
 *
 * Token changes arrive through [onRegistered], which replaced onNewToken in Firebase Messaging
 * 26; lint's MissingFirebaseInstanceTokenRefresh check only knows the old callback.
 */
@SuppressLint("MissingFirebaseInstanceTokenRefresh")
class WeldriteMessagingService : FirebaseMessagingService() {

    private val preferences get() = (application as WeldriteApplication).container.preferences

    // Both callbacks run on a Firebase worker thread, so a short blocking read is safe here.
    private fun notificationsEnabled(): Boolean = runBlocking { preferences.settings.first().notificationsEnabled }

    /** Firebase Messaging 26 replacement for onNewToken: (re)subscribe once registered. */
    override fun onRegistered(token: String) {
        PushTopics.setSubscribed(this, notificationsEnabled())
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (!notificationsEnabled()) return
        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: return
        val link = message.data["link"]?.let(Uri::parse)
        Notifications.show(this, (message.messageId ?: body).hashCode(), title, body, link)
    }
}
