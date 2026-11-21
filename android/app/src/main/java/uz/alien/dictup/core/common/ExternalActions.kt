package uz.alien.dictup.core.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri
import uz.alien.dictup.R

/** Ilovadan tashqariga chiqadigan amallar (Telegram, Play Market, brauzer, ulashish). */
object ExternalActions {

    /** Telegram profil/kanalini Telegram ilovasida ochadi, u yo'q bo'lsa brauzerda. */
    fun openTelegram(context: Context, username: String) {
        val name = username.removePrefix("@")
        context.startFirstAvailable("tg://resolve?domain=$name".toUri(), "https://t.me/$name".toUri())
    }

    /** `https://t.me/kanal/123` kabi havolani Telegram'da (post bilan) ochadi. */
    fun openTelegramLink(context: Context, url: String) {
        val match = Regex("""^(?:https?://)?(?:www\.)?(?:t|telegram)\.me/([A-Za-z0-9_]+)(?:/(\d+))?""")
            .find(url.trim())
        val deepLink = match?.let {
            val (domain, post) = it.destructured
            if (post.isEmpty()) "tg://resolve?domain=$domain" else "tg://resolve?domain=$domain&post=$post"
        }
        context.startFirstAvailable((deepLink ?: url).toUri(), url.toUri())
    }

    /** Ilovaning Play Market sahifasi (baholash uchun). */
    fun openPlayStore(context: Context) {
        val id = context.packageName
        context.startFirstAvailable(
            "market://details?id=$id".toUri(),
            "https://play.google.com/store/apps/details?id=$id".toUri(),
        )
    }

    fun shareApp(context: Context) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://play.google.com/store/apps/details?id=${context.packageName}")
        }
        context.startSafely(Intent.createChooser(send, context.getString(R.string.share_app_title)))
    }

    /**
     * Havolani brauzerda ochadi. Ilovaning o'zi ham `4000.uz` havolalarini ochgani uchun
     * brauzer aniq tanlanadi, aks holda havola yana ilovaga qaytib keladi.
     */
    fun openInBrowser(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        val browser = context.packageManager.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName }
            .firstOrNull { it != context.packageName }
        if (browser == null || !context.startSafely(intent.setPackage(browser))) {
            Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun Context.startFirstAvailable(vararg uris: Uri) {
        uris.firstOrNull { startSafely(Intent(Intent.ACTION_VIEW, it)) }
    }

    /** @return ochildimi */
    private fun Context.startSafely(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
