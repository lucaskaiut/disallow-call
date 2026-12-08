package expo.modules.callblocker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action == ACTION_HANGUP) CallManager.hangup()
  }

  companion object {
    const val ACTION_HANGUP = "expo.modules.callblocker.HANGUP"
  }
}
