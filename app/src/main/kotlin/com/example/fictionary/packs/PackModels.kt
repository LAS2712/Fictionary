package com.example.fictionary.packs

import com.example.fictionary.domain.WordDeck
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
sealed interface PackPriceModel {
  @Serializable
  @SerialName("free")
  data object Free : PackPriceModel

  @Serializable
  @SerialName("premium")
  data class Premium(
    val productId: String,
    val displayPrice: String,
  ) : PackPriceModel
}

@Serializable
data class PackCatalogEntry(
  val id: String,
  val name: String,
  val description: String,
  val emoji: String,
  val accentColorIndex: Int,
  val languageCode: String,
  val version: Int,
  val wordCount: Int,
  val downloadUrl: String,
  val priceModel: PackPriceModel = PackPriceModel.Free,
  val tags: List<String> = emptyList(),
)

@Serializable
data class PackCatalog(
  val catalogVersion: Int = 1,
  val updatedAt: String = "",
  val packs: List<PackCatalogEntry> = emptyList(),
)

/**
 * Portable .fictpack.json envelope used for both remote catalog downloads
 * and local file import/export sharing between players.
 */
@Serializable
data class ExtensionPackPayload(
  val schemaVersion: Int = 1,
  val packId: String,
  val version: Int = 1,
  val deck: WordDeck,
)
