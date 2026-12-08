package expo.modules.callblocker

import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager

/**
 * Como o app é o discador padrão, o Android chama este serviço para TODA chamada
 * recebida (inclusive de contatos), antes de o telefone tocar.
 */
class BlockerScreeningService : CallScreeningService() {

  override fun onScreenCall(details: Call.Details) {
    if (details.callDirection != Call.Details.DIRECTION_INCOMING) {
      respondToCall(details, CallResponse.Builder().build())
      return
    }

    respondToCall(
      details,
      CallResponse.Builder()
        .setDisallowCall(true)
        .setRejectCall(true)
        .setSkipNotification(true)
        .setSkipCallLog(false)
        .build()
    )

    BlockedCallEvents.record(applicationContext, numberOf(details), SOURCE)
  }

  companion object {
    const val SOURCE = "screening"

    fun numberOf(details: Call.Details): String? {
      if (details.handlePresentation != TelecomManager.PRESENTATION_ALLOWED) return null
      return details.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
    }
  }
}
