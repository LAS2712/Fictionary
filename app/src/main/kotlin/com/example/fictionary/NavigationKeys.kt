package com.example.fictionary

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data object SinglePhoneSetupRoute : NavKey

@Serializable
data object SinglePhoneGameRoute : NavKey

@Serializable
data object MultiPhoneRoute : NavKey

@Serializable
data object DecksRoute : NavKey

@Serializable
data class DeckDetailRoute(val deckId: String) : NavKey

@Serializable
data object PackStoreRoute : NavKey
