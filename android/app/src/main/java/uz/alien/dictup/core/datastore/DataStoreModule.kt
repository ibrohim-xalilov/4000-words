package uz.alien.dictup.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import uz.alien.dictup.core.common.IoDispatcher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun providePreferencesDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<Preferences> = createPreferencesDataStore(
        context = context,
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
    )
}

/**
 * Ilovadagi yagona sozlamalar ombori. Eski ilovaning SharedPreferences'i birinchi o'qishda
 * shu yerga kalit nomlari o'zgarmagan holda ko'chiriladi, so'ng ishlatilmaydigan kalitlar tozalanadi.
 * Fayl nomlari parametr: testlar ilovaning haqiqiy fayllariga tegmasligi uchun.
 */
fun createPreferencesDataStore(
    context: Context,
    scope: CoroutineScope,
    fileName: String = PreferenceKeys.DATA_STORE_NAME,
    legacySharedPrefsName: String = PreferenceKeys.LEGACY_SHARED_PREFS_NAME,
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    migrations = listOf(
        SharedPreferencesMigration(context, legacySharedPrefsName),
        ObsoleteKeysCleanup,
    ),
    scope = scope,
    produceFile = { context.preferencesDataStoreFile(fileName) },
)
