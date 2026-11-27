package com.hacybeyker.cartera.core.data.preferences.source.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Las preferencias de pantalla en DataStore. No guarda nada sensible: va sin cifrar y entra en los backups. */
class DisplayPreferencesLocalSource @Inject constructor(private val dataStore: DataStore<Preferences>) {

    // Un archivo que no se puede leer cuenta como sin preferencias: la app sigue con los valores por defecto.
    val balancesHidden: Flow<Boolean> = dataStore.data
        .catch { failure -> if (failure is IOException) emit(emptyPreferences()) else throw failure }
        .map { preferences -> preferences[BALANCES_HIDDEN] ?: false }
        .distinctUntilChanged()

    suspend fun setBalancesHidden(hidden: Boolean) {
        try {
            dataStore.edit { preferences -> preferences[BALANCES_HIDDEN] = hidden }
        } catch (_: IOException) {
            // Sin espacio o sin acceso al archivo, lo guardado no cambia y el interruptor, que lo refleja, tampoco.
        }
    }

    companion object {
        const val FILE_NAME = "cartera_preferences"
        private val BALANCES_HIDDEN = booleanPreferencesKey("balances_hidden")
    }
}
