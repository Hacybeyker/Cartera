package com.hacybeyker.cartera.core.domain.preferences

import javax.inject.Inject

class SetBalancesHiddenUseCase @Inject constructor(private val repository: DisplayPreferencesRepository) {
    suspend operator fun invoke(hidden: Boolean) = repository.setBalancesHidden(hidden)
}
