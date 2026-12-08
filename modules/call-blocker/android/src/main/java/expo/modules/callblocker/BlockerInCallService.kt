package expo.modules.callblocker

import android.content.Intent
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService

/**
 * Serviço de chamada do discador padrão. Chamadas recebidas já foram barradas pelo
 * BlockerScreeningService; se alguma chegar aqui mesmo assim (ex.: o filtro expirou),
 * ela é recusada e registrada. Chamadas feitas pelo usuário ganham a tela de chamada.
 */
class BlockerInCallService : InCallService() {

  override fun onCreate() {
    super.onCreate()
    CallManager.service = this
  }

  override fun onDestroy() {
    if (CallManager.service === this) CallManager.service = null
    CallNotification.cancel(this)
    super.onDestroy()
  }

  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)

    if (call.details.callDirection == Call.Details.DIRECTION_INCOMING) {
      call.reject(false, null)
      BlockedCallEvents.record(applicationContext, numberOfIncoming(call), SOURCE)
      return
    }

    CallManager.add(call)
    CallNotification.show(this)
    startActivity(
      Intent(this, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
  }

  override fun onCallRemoved(call: Call) {
    super.onCallRemoved(call)
    CallManager.remove(call)
    if (CallManager.primary == null) CallNotification.cancel(this) else CallNotification.show(this)
  }

  override fun onCallAudioStateChanged(audioState: CallAudioState?) {
    super.onCallAudioStateChanged(audioState)
    CallManager.notifyChanged()
  }

  private fun numberOfIncoming(call: Call): String? =
    if (call.details.handlePresentation == android.telecom.TelecomManager.PRESENTATION_ALLOWED) {
      CallManager.numberOf(call)
    } else {
      null
    }

  companion object {
    const val SOURCE = "incall"
  }
}
