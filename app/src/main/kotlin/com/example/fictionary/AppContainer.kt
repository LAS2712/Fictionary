package com.example.fictionary

import android.content.Context
import com.example.fictionary.data.BuiltInDecks
import com.example.fictionary.data.DeckRepository
import com.example.fictionary.packs.LocalPreviewBillingProvider
import com.example.fictionary.packs.PackBillingProvider
import com.example.fictionary.packs.PackStoreRepository

object AppContainer {
  @Volatile
  private var initialized = false

  lateinit var appContext: Context
    private set

  lateinit var deckRepository: DeckRepository
    private set

  lateinit var billingProvider: PackBillingProvider
    private set

  lateinit var packStoreRepository: PackStoreRepository
    private set

  fun init(context: Context) {
    if (initialized) return
    synchronized(this) {
      if (initialized) return
      appContext = context.applicationContext
      BuiltInDecks.init(appContext)
      deckRepository = DeckRepository(appContext)
      billingProvider = LocalPreviewBillingProvider(appContext.filesDir)
      packStoreRepository = PackStoreRepository(
        context = appContext,
        deckRepository = deckRepository,
        billingProvider = billingProvider,
      )
      initialized = true
    }
  }
}
