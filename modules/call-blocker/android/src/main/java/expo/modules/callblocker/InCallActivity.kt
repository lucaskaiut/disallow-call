package expo.modules.callblocker

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.Call
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Tela das ligações feitas pelo usuário (o app é o discador padrão). */
class InCallActivity : Activity() {

  private val handler = Handler(Looper.getMainLooper())
  private lateinit var nameView: TextView
  private lateinit var stateView: TextView
  private lateinit var keypad: GridLayout
  private lateinit var simList: LinearLayout
  private lateinit var controls: LinearLayout
  private lateinit var muteButton: Button
  private lateinit var speakerButton: Button
  private lateinit var keypadButton: Button
  private lateinit var hangupButton: Button
  private var proximityLock: PowerManager.WakeLock? = null
  private var finishing = false

  private val listener: () -> Unit = { handler.post { render() } }
  private val ticker = object : Runnable {
    override fun run() {
      render()
      handler.postDelayed(this, 1000)
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.statusBarColor = BG
    window.navigationBarColor = BG
    setContentView(buildLayout())

    val pm = getSystemService(PowerManager::class.java)
    if (pm?.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK) == true) {
      proximityLock = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "disallowcall:proximity")
    }
  }

  override fun onStart() {
    super.onStart()
    CallManager.addListener(listener)
    handler.post(ticker)
  }

  override fun onStop() {
    CallManager.removeListener(listener)
    handler.removeCallbacks(ticker)
    super.onStop()
  }

  override fun onDestroy() {
    releaseProximity()
    super.onDestroy()
  }

  // ---------- render ----------

  private fun render() {
    val call = CallManager.primary
    if (call == null || CallManager.stateOf(call) == Call.STATE_DISCONNECTED) {
      stateView.text = "Ligação encerrada"
      controls.visibility = View.INVISIBLE
      hangupButton.isEnabled = false
      releaseProximity()
      if (!finishing) {
        finishing = true
        handler.postDelayed({ finishAndRemoveTask() }, 900)
      }
      return
    }

    val number = CallManager.numberOf(call)
    nameView.text = ContactLookup.nameFor(this, number) ?: number ?: "Número desconhecido"

    val state = CallManager.stateOf(call)
    stateView.text = when (state) {
      Call.STATE_DIALING, Call.STATE_NEW -> "Chamando…"
      Call.STATE_CONNECTING -> "Conectando…"
      Call.STATE_ACTIVE -> elapsed(call.details.connectTimeMillis)
      Call.STATE_HOLDING -> "Em espera"
      Call.STATE_DISCONNECTING -> "Encerrando…"
      Call.STATE_SELECT_PHONE_ACCOUNT -> "Escolha o chip"
      Call.STATE_RINGING -> "Recebendo ligação"
      else -> ""
    }

    val selectingSim = state == Call.STATE_SELECT_PHONE_ACCOUNT
    simList.visibility = if (selectingSim) View.VISIBLE else View.GONE
    controls.visibility = if (selectingSim) View.GONE else View.VISIBLE
    if (selectingSim && simList.childCount == 0) fillSimList(call)

    styleToggle(muteButton, CallManager.isMuted)
    styleToggle(speakerButton, CallManager.isSpeakerOn)
    styleToggle(keypadButton, keypad.visibility == View.VISIBLE)

    if (state == Call.STATE_ACTIVE && !CallManager.isSpeakerOn) acquireProximity() else releaseProximity()
  }

  private fun elapsed(connectTime: Long): String {
    if (connectTime <= 0) return "Em ligação"
    val s = (System.currentTimeMillis() - connectTime) / 1000
    return "%02d:%02d".format(s / 60, s % 60)
  }

  @Suppress("DEPRECATION")
  private fun fillSimList(call: Call) {
    val telecom = getSystemService(TelecomManager::class.java)
    val fromExtras = listOf(call.details.intentExtras, call.details.extras).firstNotNullOfOrNull { b ->
      b?.let {
        if (Build.VERSION.SDK_INT >= 33) it.getParcelableArrayList(Call.AVAILABLE_PHONE_ACCOUNTS, PhoneAccountHandle::class.java)
        else it.getParcelableArrayList<PhoneAccountHandle>(Call.AVAILABLE_PHONE_ACCOUNTS)
      }?.takeIf { list -> list.isNotEmpty() }
    }
    val accounts: List<PhoneAccountHandle> = fromExtras
      ?: try { telecom?.callCapablePhoneAccounts.orEmpty() } catch (_: SecurityException) { emptyList() }

    accounts.forEachIndexed { index, handle ->
      val label = telecom?.getPhoneAccount(handle)?.label?.toString() ?: "Chip ${index + 1}"
      simList.addView(pillButton(label, ACCENT_SOFT) { CallManager.selectAccount(handle) }, fullWidth())
    }
    if (accounts.isEmpty()) {
      simList.addView(TextView(this).apply {
        text = "Nenhum chip disponível"
        setTextColor(MUTED)
        gravity = Gravity.CENTER
      })
    }
  }

  // ---------- proximidade ----------

  private fun acquireProximity() {
    proximityLock?.takeIf { !it.isHeld }?.acquire(60 * 60 * 1000L)
  }

  private fun releaseProximity() {
    proximityLock?.takeIf { it.isHeld }?.release()
  }

  // ---------- layout ----------

  private fun buildLayout(): View {
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setBackgroundColor(BG)
      setPadding(dp(24), dp(72), dp(24), dp(40))
      gravity = Gravity.CENTER_HORIZONTAL
    }

    nameView = TextView(this).apply {
      setTextColor(Color.WHITE)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
      typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
      gravity = Gravity.CENTER
      maxLines = 2
    }
    stateView = TextView(this).apply {
      setTextColor(MUTED)
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
      gravity = Gravity.CENTER
      setPadding(0, dp(10), 0, 0)
    }
    root.addView(nameView, fullWidth())
    root.addView(stateView, fullWidth())

    val middle = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER
    }
    keypad = buildKeypad().apply { visibility = View.GONE }
    simList = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      visibility = View.GONE
    }
    middle.addView(keypad, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    middle.addView(simList, fullWidth())
    root.addView(middle, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

    controls = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER
    }
    muteButton = pillButton("Mudo", SURFACE) { CallManager.toggleMute() }
    keypadButton = pillButton("Teclado", SURFACE) {
      keypad.visibility = if (keypad.visibility == View.VISIBLE) View.GONE else View.VISIBLE
      render()
    }
    speakerButton = pillButton("Viva-voz", SURFACE) { CallManager.toggleSpeaker() }
    listOf(muteButton, keypadButton, speakerButton).forEach {
      controls.addView(it, LinearLayout.LayoutParams(0, dp(56), 1f).apply { setMargins(dp(6), 0, dp(6), 0) })
    }
    root.addView(controls, fullWidth())

    hangupButton = pillButton("Encerrar", HANGUP) { CallManager.hangup() }.apply {
      setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
    }
    root.addView(hangupButton, LinearLayout.LayoutParams(MATCH_PARENT, dp(64)).apply { topMargin = dp(24) })

    return root
  }

  private fun buildKeypad(): GridLayout {
    val grid = GridLayout(this).apply {
      columnCount = 3
      setPadding(0, dp(24), 0, dp(24))
    }
    "123456789*0#".forEach { digit ->
      val key = TextView(this).apply {
        text = digit.toString()
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
        gravity = Gravity.CENTER
        background = circle(SURFACE)
        isClickable = true
        setOnClickListener { CallManager.playDtmf(digit) }
      }
      grid.addView(key, GridLayout.LayoutParams().apply {
        width = dp(72); height = dp(72)
        setMargins(dp(10), dp(8), dp(10), dp(8))
      })
    }
    return grid
  }

  private fun pillButton(label: String, color: Int, onClick: () -> Unit) = Button(this).apply {
    text = label
    isAllCaps = false
    setTextColor(Color.WHITE)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
    stateListAnimator = null
    background = rounded(color)
    setOnClickListener { onClick() }
  }

  private fun styleToggle(button: Button, on: Boolean) {
    button.background = rounded(if (on) ACCENT_SOFT else SURFACE)
  }

  private fun rounded(color: Int) = GradientDrawable().apply {
    cornerRadius = dp(28).toFloat()
    setColor(color)
  }

  private fun circle(color: Int) = GradientDrawable().apply {
    shape = GradientDrawable.OVAL
    setColor(color)
  }

  private fun fullWidth() = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { bottomMargin = dp(8) }

  private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

  companion object {
    private val BG = Color.parseColor("#0E1116")
    private val SURFACE = Color.parseColor("#1C222B")
    private val MUTED = Color.parseColor("#8B95A5")
    private val ACCENT_SOFT = Color.parseColor("#2F4A6B")
    private val HANGUP = Color.parseColor("#D93B3B")
  }
}
