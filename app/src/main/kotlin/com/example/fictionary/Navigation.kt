package com.example.fictionary

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.fictionary.ui.decks.DeckDetailScreen
import com.example.fictionary.ui.decks.DecksScreen
import com.example.fictionary.ui.home.HomeScreen
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.i18n.stringsFor
import com.example.fictionary.ui.multiphone.MultiPhoneScreen
import com.example.fictionary.ui.multiphone.MultiPhoneViewModel
import com.example.fictionary.ui.packs.PackStoreScreen
import com.example.fictionary.ui.singlephone.SinglePhoneGameScreen
import com.example.fictionary.ui.singlephone.SinglePhoneGameViewModel
import com.example.fictionary.ui.singlephone.SinglePhoneSetupScreen

@Composable
fun MainNavigation() {
  val appLanguage by AppContainer.deckRepository.appLanguage.collectAsState()
  val strings = remember(appLanguage) { stringsFor(appLanguage) }
  val layoutDirection = if (appLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

  val backStack = rememberNavBackStack(HomeRoute)
  val singlePhoneViewModel: SinglePhoneGameViewModel = viewModel()
  val multiPhoneViewModel: MultiPhoneViewModel = viewModel()

  CompositionLocalProvider(
    LocalStrings provides strings,
    LocalLayoutDirection provides layoutDirection,
  ) {
    NavDisplay(
      backStack = backStack,
      onBack = {
        if (backStack.size > 1) {
          backStack.removeLastOrNull()
        }
      },
      entryProvider = entryProvider {
        entry<HomeRoute> {
          HomeScreen(
            onSinglePhoneClick = { backStack.add(SinglePhoneSetupRoute) },
            onMultiPhoneClick = { backStack.add(MultiPhoneRoute) },
            onDecksClick = { backStack.add(DecksRoute) },
            onPackStoreClick = { backStack.add(PackStoreRoute) },
          )
        }

        entry<SinglePhoneSetupRoute> {
          SinglePhoneSetupScreen(
            viewModel = singlePhoneViewModel,
            onBack = { backStack.removeLastOrNull() },
            onStartGame = { backStack.add(SinglePhoneGameRoute) },
          )
        }

        entry<SinglePhoneGameRoute> {
          SinglePhoneGameScreen(
            viewModel = singlePhoneViewModel,
            onExitGame = {
              while (backStack.size > 1) {
                backStack.removeLastOrNull()
              }
            },
          )
        }

        entry<MultiPhoneRoute> {
          MultiPhoneScreen(
            viewModel = multiPhoneViewModel,
            onBack = { backStack.removeLastOrNull() },
          )
        }

        entry<DecksRoute> {
          DecksScreen(
            onBack = { backStack.removeLastOrNull() },
            onOpenDeck = { deckId -> backStack.add(DeckDetailRoute(deckId)) },
            onOpenPackStore = { backStack.add(PackStoreRoute) },
          )
        }

        entry<DeckDetailRoute> { route ->
          DeckDetailScreen(
            deckId = route.deckId,
            onBack = { backStack.removeLastOrNull() },
          )
        }

        entry<PackStoreRoute> {
          PackStoreScreen(
            onBack = { backStack.removeLastOrNull() },
          )
        }
      },
    )
  }
}
