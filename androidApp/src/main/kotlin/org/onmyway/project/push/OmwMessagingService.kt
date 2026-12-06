package org.onmyway.project.push

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.onmyway.project.MainActivity
import org.onmyway.project.R
import org.onmyway.project.domain.repository.PushRepository
import org.onmyway.project.domain.repository.VerificationRepository
import org.onmyway.project.feature.chat.presentation.CurrentChatRoomTracker

import androidx.core.app.Person
import org.onmyway.project.core.push.ChatNotificationHistory
import java.util.ArrayDeque

/**
 * Receives Firebase messages.
 * - App in background: Android shows the notification itself; tapping it opens MainActivity with the data as extras.
 * - App in foreground: Android does not show it, so we do, with the same extras.
 */
class OmwMessagingService : FirebaseMessagingService(), KoinComponent {
    private val pushRepository: PushRepository by inject()
    private val scope: CoroutineScope by inject()
    private val verificationRepository: VerificationRepository by inject()

    override fun onNewToken(token: String) {
        scope.launch { pushRepository.registerToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // App is open: a review decision should show on Profile / Verification Centre right away.
        if (message.data["type"] == "verification") {
            scope.launch { verificationRepository.refresh() }
        }
        val title = message.notification?.title ?: return
        val body = message.notification?.body.orEmpty()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            message.data.forEach { (key, value) -> putExtra(key, value) }
        }
        val roomId = message.data["room_id"]
        val group = roomId ?: message.data["request_id"] ?: message.data["booking_id"]
        
        if (group != null && group == CurrentChatRoomTracker.currentRoomId.value) {
            return
        }

        val requestCode = (group ?: message.messageId ?: title).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(this, NotificationChannels.DEFAULT)
            .setSmallIcon(R.drawable.ic_stat_omw)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        if (roomId != null) {
            val history = ChatNotificationHistory.histories.getOrPut(roomId) { ArrayDeque() }
            synchronized(history) {
                history.addLast(body)
                while (history.size > 5) {
                    history.removeFirst()
                }
            }

            val userPerson = Person.Builder().setName("Me").build()
            val senderPerson = Person.Builder().setName(title).build()

            val messagingStyle = NotificationCompat.MessagingStyle(userPerson)
                .setConversationTitle(title)

            synchronized(history) {
                history.forEach { msg ->
                    messagingStyle.addMessage(msg, System.currentTimeMillis(), senderPerson)
                }
            }

            builder.setStyle(messagingStyle)
        } else {
            builder.setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }

        NotificationManagerCompat.from(this).notify(group, 0, builder.build())
    }
}
