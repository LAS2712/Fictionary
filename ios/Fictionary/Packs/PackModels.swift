import Foundation

public enum PackPriceModel: Codable, Equatable, Sendable {
  case free
  case premium(productId: String, displayPrice: String)

  enum CodingKeys: String, CodingKey {
    case type, productId, displayPrice
  }

  public init(from decoder: Decoder) throws {
    let c = try decoder.container(keyedBy: CodingKeys.self)
    let type = try c.decode(String.self, forKey: .type)
    if type.lowercased().contains("premium") {
      self = .premium(
        productId: try c.decode(String.self, forKey: .productId),
        displayPrice: try c.decode(String.self, forKey: .displayPrice)
      )
    } else {
      self = .free
    }
  }

  public func encode(to encoder: Encoder) throws {
    var c = encoder.container(keyedBy: CodingKeys.self)
    switch self {
    case .free:
      try c.encode("free", forKey: .type)
    case .premium(let productId, let displayPrice):
      try c.encode("premium", forKey: .type)
      try c.encode(productId, forKey: .productId)
      try c.encode(displayPrice, forKey: .displayPrice)
    }
  }
}

public struct PackCatalogEntry: Codable, Identifiable, Equatable, Sendable {
  public var id: String
  public var name: String
  public var description: String
  public var emoji: String
  public var accentColorIndex: Int
  public var languageCode: String
  public var version: Int
  public var wordCount: Int
  public var downloadUrl: String
  public var priceModel: PackPriceModel
  public var tags: [String]
}

public struct PackCatalog: Codable, Equatable, Sendable {
  public var catalogVersion: Int
  public var updatedAt: String
  public var packs: [PackCatalogEntry]

  public init(catalogVersion: Int = 1, updatedAt: String = "", packs: [PackCatalogEntry] = []) {
    self.catalogVersion = catalogVersion
    self.updatedAt = updatedAt
    self.packs = packs
  }
}

/// Portable .fictpack.json format shared identically between Android and iOS.
public struct ExtensionPackPayload: Codable, Equatable, Sendable {
  public var schemaVersion: Int
  public var packId: String
  public var version: Int
  public var deck: WordDeck

  public init(schemaVersion: Int = 1, packId: String, version: Int = 1, deck: WordDeck) {
    self.schemaVersion = schemaVersion
    self.packId = packId
    self.version = version
    self.deck = deck
  }
}
