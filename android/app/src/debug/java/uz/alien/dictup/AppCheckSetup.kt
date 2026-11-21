package uz.alien.dictup

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug build: App Check debug provayderi. Birinchi ishga tushishda logcat'ga "DebugAppCheckProvider"
 * tegi bilan debug token chiqadi. Uni Firebase konsolida App Check → Apps → Manage debug tokens
 * bo'limiga qo'shish kerak, aks holda Firestore so'rovlari rad etiladi.
 */
object AppCheckSetup {
    fun install() {
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
    }
}
