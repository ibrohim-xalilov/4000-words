package uz.alien.dictup.core.common

import android.util.Log
import uz.alien.dictup.BuildConfig

/** Faqat debug build'da yoziladi. Release'da hech narsa (maxfiy ma'lumot ham) log qilinmaydi. */
object AppLog {

    fun d(tag: String, message: () -> String) {
        if (BuildConfig.DEBUG) Log.d(tag, message())
    }

    fun w(tag: String, throwable: Throwable? = null, message: () -> String) {
        if (BuildConfig.DEBUG) Log.w(tag, message(), throwable)
    }
}
