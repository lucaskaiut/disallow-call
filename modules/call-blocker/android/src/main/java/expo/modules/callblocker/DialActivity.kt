package expo.modules.callblocker

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle

/**
 * Recebe ACTION_DIAL / tel: de outros apps e abre o teclado do app
 * via deep link: disallowcall://discar?numero=...
 */
class DialActivity : Activity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val number = intent?.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart.orEmpty()

    val deepLink = Uri.Builder()
      .scheme(DEEP_LINK_SCHEME)
      .authority("discar")
      .apply { if (number.isNotBlank()) appendQueryParameter("numero", number) }
      .build()

    val target = Intent(Intent.ACTION_VIEW, deepLink)
      .setPackage(packageName)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    try {
      startActivity(target)
    } catch (_: Exception) {
      packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
    }
    finish()
  }

  companion object {
    /** Deve ser igual ao "scheme" do app.json. */
    const val DEEP_LINK_SCHEME = "disallowcall"
  }
}
