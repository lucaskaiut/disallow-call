package expo.modules.callblocker

import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.PhoneAccountHandle
import android.telecom.VideoProfile

/** Estado compartilhado entre o InCallService, a tela de chamada e a notificação. */
object CallManager {
  var service: BlockerInCallService? = null
  private val calls = mutableListOf<Call>()
  private val listeners = mutableSetOf<() -> Unit>()

  private val callback = object : Call.Callback() {
    override fun onStateChanged(call: Call, state: Int) = notifyChanged()
    override fun onDetailsChanged(call: Call, details: Call.Details) = notifyChanged()
  }

  fun add(call: Call) {
    calls += call
    call.registerCallback(callback)
    notifyChanged()
  }

  fun remove(call: Call) {
    call.unregisterCallback(callback)
    calls -= call
    notifyChanged()
  }

  fun addListener(l: () -> Unit) { listeners += l }
  fun removeListener(l: () -> Unit) { listeners -= l }
  fun notifyChanged() { listeners.toList().forEach { it() } }

  /** A chamada mostrada na tela: a ativa, senão a primeira ainda viva. */
  val primary: Call?
    get() = calls.firstOrNull { stateOf(it) == Call.STATE_ACTIVE }
      ?: calls.firstOrNull { stateOf(it) != Call.STATE_DISCONNECTED }
      ?: calls.firstOrNull()

  val audioState: CallAudioState? get() = service?.callAudioState

  val isMuted: Boolean get() = audioState?.isMuted == true

  val isSpeakerOn: Boolean get() = audioState?.route == CallAudioState.ROUTE_SPEAKER

  fun hangup() {
    primary?.let { call ->
      if (stateOf(call) == Call.STATE_RINGING) call.reject(false, null) else call.disconnect()
    }
  }

  fun answer() {
    primary?.answer(VideoProfile.STATE_AUDIO_ONLY)
  }

  fun toggleMute() {
    service?.setMuted(!isMuted)
  }

  @Suppress("DEPRECATION")
  fun toggleSpeaker() {
    val svc = service ?: return
    val route = if (isSpeakerOn) {
      val supported = svc.callAudioState?.supportedRouteMask ?: 0
      when {
        supported and CallAudioState.ROUTE_WIRED_HEADSET != 0 -> CallAudioState.ROUTE_WIRED_HEADSET
        supported and CallAudioState.ROUTE_BLUETOOTH != 0 -> CallAudioState.ROUTE_BLUETOOTH
        else -> CallAudioState.ROUTE_EARPIECE
      }
    } else {
      CallAudioState.ROUTE_SPEAKER
    }
    svc.setAudioRoute(route)
  }

  fun playDtmf(digit: Char) {
    primary?.let {
      it.playDtmfTone(digit)
      it.stopDtmfTone()
    }
  }

  fun selectAccount(handle: PhoneAccountHandle) {
    primary?.phoneAccountSelected(handle, false)
  }

  @Suppress("DEPRECATION")
  fun stateOf(call: Call): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) call.details.state else call.state

  fun numberOf(call: Call): String? = call.details.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
}
