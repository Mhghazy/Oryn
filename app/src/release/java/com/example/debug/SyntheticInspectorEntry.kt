package com.example.debug

import androidx.compose.runtime.Composable
import com.example.domain.model.DiscoveryProfile
import com.example.domain.model.UserAccount

/**
 * Release build stub: Synthetic Developer Inspector is strictly compiled out
 * and unavailable in all release builds.
 */
object SyntheticInspectorEntry {
    const val IS_AVAILABLE: Boolean = false

    @Composable
    fun SettingsSection(onOpenInspector: () -> Unit) = Unit

    @Composable
    fun InspectorModal(
        seekerAccount: UserAccount,
        seekerProfile: DiscoveryProfile,
        isLiveSession: Boolean = false,
        isSyncingFakePool: Boolean = false,
        syncProgress: Pair<Int, Int>? = null,
        onGenerate1000PoolToFirestore: (Boolean) -> Unit = {},
        onDismiss: () -> Unit
    ) = Unit
}
