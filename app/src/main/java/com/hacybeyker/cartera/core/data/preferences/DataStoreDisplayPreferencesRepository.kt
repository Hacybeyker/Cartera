package com.hacybeyker.cartera.core.data.preferences

import com.hacybeyker.cartera.core.data.preferences.source.local.DisplayPreferencesLocalSource
import com.hacybeyker.cartera.core.domain.preferences.DisplayPreferencesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class DataStoreDisplayPreferencesRepository @Inject constructor(private val local: DisplayPreferencesLocalSource) :
    DisplayPreferencesRepository {

    override fun observeBalancesHidden(): Flow<Boolean> = local.balancesHidden

    override suspend fun setBalancesHidden(hidden: Boolean) = local.setBalancesHidden(hidden)
}
