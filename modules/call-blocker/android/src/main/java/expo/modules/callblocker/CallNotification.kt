package expo.modules.callblocker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/** Notificação fixa enquanto há uma ligação em curso (com botão "Encerrar"). */
object CallNotification {
  private const val CHANNEL_ID = "ongoing_call"
  private const val NOTIFICATION_ID = 7001

  fun show(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(CHANNEL_ID) == null) {
      manager.createNotificationChannel(
        NotificationChannel(CHANNEL_ID, "Ligação em curso", NotificationManager.IMPORTANCE_LOW)
      )
    }

    val call = CallManager.primary
    val number = call?.let { CallManager.numberOf(it) } ?: "Ligação"
    val name = ContactLookup.nameFor(context, number)

    val open = PendingIntent.getActivity(
      context, 0,
      Intent(context, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val hangup = PendingIntent.getBroadcast(
      context, 1,
      Intent(context, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_HANGUP),
      PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val notification = Notification.Builder(context, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.sym_call_outgoing)
      .setContentTitle(name ?: number)
      .setContentText("Ligação em curso")
      .setCategory(Notification.CATEGORY_CALL)
      .setOngoing(true)
      .setContentIntent(open)
      .addAction(Notification.Action.Builder(null, "Encerrar", hangup).build())
      .build()

    try {
      manager.notify(NOTIFICATION_ID, notification)
    } catch (_: SecurityException) {
      // Sem POST_NOTIFICATIONS: a tela de chamada continua funcionando.
    }
  }

  fun cancel(context: Context) {
    context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
  }
}
