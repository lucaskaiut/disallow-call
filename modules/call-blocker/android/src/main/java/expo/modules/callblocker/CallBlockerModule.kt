package expo.modules.callblocker

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.telecom.TelecomManager
import expo.modules.kotlin.exception.CodedException
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

private const val REQUEST_DIALER_ROLE = 4711

class CallBlockerModule : Module() {
  private val context: Context
    get() = appContext.reactContext ?: throw CodedException("ERR_NO_CONTEXT", "React context indisponível", null)

  override fun definition() = ModuleDefinition {
    Name("CallBlocker")

    Events("onCallBlocked", "onDefaultDialerChanged")

    OnCreate {
      BlockedCallEvents.listener = { call -> sendEvent("onCallBlocked", call.toMap()) }
    }

    OnDestroy {
      BlockedCallEvents.listener = null
    }

    OnActivityResult { _, payload ->
      if (payload.requestCode == REQUEST_DIALER_ROLE) {
        sendEvent("onDefaultDialerChanged", mapOf("isDefault" to isDefaultDialer()))
      }
    }

    Function("isDefaultDialer") { isDefaultDialer() }

    AsyncFunction("requestDefaultDialer") {
      val activity = appContext.currentActivity
        ?: throw CodedException("ERR_NO_ACTIVITY", "Nenhuma tela ativa", null)
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager == null || !roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
        throw CodedException("ERR_ROLE_UNAVAILABLE", "Este aparelho não permite trocar o app de telefone", null)
      }
      if (roleManager.isRoleHeld(RoleManager.ROLE_DIALER)) return@AsyncFunction true
      activity.startActivityForResult(roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER), REQUEST_DIALER_ROLE)
      false
    }

    Function("openDefaultAppsSettings") {
      val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(intent)
    }

    AsyncFunction("getBlockedCalls") { limit: Int ->
      BlockedCallStore.get(context).list(limit).map { it.toMap() }
    }

    AsyncFunction("deleteBlockedCall") { id: Double ->
      BlockedCallStore.get(context).delete(id.toLong())
    }

    AsyncFunction("clearBlockedCalls") {
      BlockedCallStore.get(context).clear()
    }

    AsyncFunction("placeCall") { number: String ->
      val telecom = context.getSystemService(TelecomManager::class.java)
        ?: throw CodedException("ERR_NO_TELECOM", "Telefonia indisponível", null)
      try {
        telecom.placeCall(Uri.fromParts("tel", number, null), null)
      } catch (e: SecurityException) {
        throw CodedException("ERR_CALL_PERMISSION", "Permissão de ligação negada", e)
      }
    }
  }

  private fun isDefaultDialer(): Boolean {
    val ctx = appContext.reactContext ?: return false
    return ctx.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == ctx.packageName
  }
}
