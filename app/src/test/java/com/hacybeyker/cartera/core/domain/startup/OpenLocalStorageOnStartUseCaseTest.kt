package com.hacybeyker.cartera.core.domain.startup

import com.hacybeyker.cartera.core.domain.flags.FeatureFlag
import com.hacybeyker.cartera.core.testing.FakeFeatureFlags
import javax.inject.Provider
import org.junit.Assert.assertEquals
import org.junit.Test

class OpenLocalStorageOnStartUseCaseTest {
    private val flags = FakeFeatureFlags()
    private var built = 0
    private var opened = 0
    private val storage = Provider {
        built++
        LocalStorage { opened++ }
    }
    private val openLocalStorageOnStart = OpenLocalStorageOnStartUseCase(flags, storage)

    @Test
    fun `with the flag off the storage is neither built nor opened when the app starts`() {
        openLocalStorageOnStart()

        assertEquals(0, built)
        assertEquals(0, opened)
    }

    @Test
    fun `with the flag on the storage is already open when the call returns`() {
        flags.enabled += FeatureFlag.STORAGE_EAGER_OPEN

        openLocalStorageOnStart()

        assertEquals(1, built)
        assertEquals(1, opened)
    }

    @Test
    fun `only its own flag chooses the path`() {
        flags.enabled += FeatureFlag.entries - FeatureFlag.STORAGE_EAGER_OPEN

        openLocalStorageOnStart()

        assertEquals(0, opened)
    }
}
