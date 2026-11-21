package uz.alien.dictup.core.network

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import uz.alien.dictup.BuildConfig
import uz.alien.dictup.core.common.IoDispatcher
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class DistManifest(
    @SerialName("format_version") val formatVersion: Int,
    val parts: List<DistPart>,
)

@Serializable
data class DistPart(
    val path: String,
    val sha256: String,
    val kind: String? = null,
)

/**
 * Serverdagi `dist/v1` paketi (Cloudflare R2): `manifest.json`, `schema.json` va
 * gzip'langan `.data` qismlari. Xatolar exception bo'lib chiqadi, chaqiruvchi hal qiladi.
 */
@Singleton
class DistRemoteDataSource @Inject constructor(
    private val client: OkHttpClient,
    private val json: Json,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    suspend fun manifest(): DistManifest = json.decodeFromString(String(get("manifest.json")))

    /** Jadval nomi -> ustunlar tartibi. */
    suspend fun schema(): Map<String, List<String>> = json.decodeFromString(String(get("schema.json")))

    /** Qismni yuklaydi, sha256 ni tekshiradi va gzip'ni ochadi. */
    suspend fun partText(part: DistPart): String {
        val bytes = get(part.path)
        val actual = sha256Hex(bytes)
        if (!actual.equals(part.sha256, ignoreCase = true)) {
            throw IOException("Hash mismatch for ${part.path}")
        }
        return withContext(ioDispatcher) {
            GZIPInputStream(bytes.inputStream()).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    private suspend fun get(path: String): ByteArray = withContext(ioDispatcher) {
        val request = Request.Builder().url(BASE_URL + path).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code} for $path")
            response.body.bytes()
        }
    }

    companion object {
        const val COMMON_PATH = "common.data.gz"
        private const val BASE_URL = "${BuildConfig.R2_BASE_URL}dist/v1/"

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    }
}
