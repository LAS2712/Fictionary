package com.example.fictionary.packs

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

/**
 * Abstraction for pack monetization / entitlements.
 *
 * Swap [LocalPreviewBillingProvider] with a Google Play Billing Library
 * (`BillingClient`) implementation when publishing paid extension packs
 * to Google Play — no UI or pack-download code needs to change.
 */
interface PackBillingProvider {
  val ownedProductIds: StateFlow<Set<String>>

  fun isOwned(productId: String): Boolean = productId in ownedProductIds.value

  suspend fun purchase(productId: String): Result<Unit>

  suspend fun restorePurchases(): Result<Set<String>>
}

class LocalPreviewBillingProvider(private val storageDir: File) : PackBillingProvider {
  private val json = Json { ignoreUnknownKeys = true }
  private val entitlementsFile = File(storageDir, "fictionary_entitlements.json")

  private val _ownedProductIds = MutableStateFlow(loadOwned())
  override val ownedProductIds: StateFlow<Set<String>> = _ownedProductIds.asStateFlow()

  override suspend fun purchase(productId: String): Result<Unit> {
    return runCatching {
      _ownedProductIds.update { current ->
        val next = current + productId
        saveOwned(next)
        next
      }
    }
  }

  override suspend fun restorePurchases(): Result<Set<String>> {
    val loaded = loadOwned()
    _ownedProductIds.value = loaded
    return Result.success(loaded)
  }

  private fun loadOwned(): Set<String> = runCatching {
    if (!entitlementsFile.exists()) return emptySet()
    json.decodeFromString<List<String>>(entitlementsFile.readText()).toSet()
  }.getOrDefault(emptySet())

  private fun saveOwned(ids: Set<String>) {
    runCatching {
      storageDir.mkdirs()
      val tmp = File(storageDir, "${entitlementsFile.name}.tmp")
      tmp.writeText(json.encodeToString(ids.toList()))
      if (entitlementsFile.exists()) entitlementsFile.delete()
      tmp.renameTo(entitlementsFile)
    }
  }
}
