import Foundation
import Combine

@MainActor
public final class PackStoreRepository: ObservableObject {
  @Published public private(set) var catalogUrl: String = ""
  @Published public private(set) var catalog: PackCatalog = PackCatalog()
  @Published public private(set) var isLoadingCatalog = false
  @Published public private(set) var statusNote: String?
  @Published public private(set) var downloadingPackIds: Set<String> = []

  public let deckRepository: DeckRepository
  public let billingProvider: LocalPreviewBillingProvider

  private let storageDir: URL
  private let resourceLoader: (String, String) -> Data?
  private let decoder = JSONDecoder()
  private let encoder: JSONEncoder = {
    let e = JSONEncoder()
    e.outputFormatting = [.prettyPrinted, .sortedKeys]
    return e
  }()

  private var catalogConfigFile: URL { storageDir.appendingPathComponent("fictionary_catalog_url.txt") }

  public init(
    storageDir: URL? = nil,
    deckRepository: DeckRepository,
    billingProvider: LocalPreviewBillingProvider,
    resourceLoader: ((String, String) -> Data?)? = nil
  ) {
    let dir = storageDir ?? (FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
      ?? FileManager.default.temporaryDirectory).appendingPathComponent("Fictionary", isDirectory: true)
    try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    self.storageDir = dir
    self.deckRepository = deckRepository
    self.billingProvider = billingProvider
    self.resourceLoader = resourceLoader ?? Self.bundleLoader
    self.catalogUrl = (try? String(contentsOf: catalogConfigFile, encoding: .utf8))?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
  }

  public func setCatalogUrl(_ url: String) {
    let clean = url.trimmingCharacters(in: .whitespacesAndNewlines)
    catalogUrl = clean
    try? clean.write(to: catalogConfigFile, atomically: true, encoding: .utf8)
  }

  public func refreshCatalog() async {
    isLoadingCatalog = true
    statusNote = nil
    defer { isLoadingCatalog = false }

    if let url = URL(string: catalogUrl), (catalogUrl.hasPrefix("https://") || catalogUrl.hasPrefix("http://")) {
      if let (data, resp) = try? await URLSession.shared.data(from: url),
         let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode),
         let remote = try? decoder.decode(PackCatalog.self, from: data) {
        catalog = remote
        statusNote = "Synced from remote catalog"
        return
      }
    }

    if let data = resourceLoader("packs", "catalog.json"),
       let bundled = try? decoder.decode(PackCatalog.self, from: data) {
      catalog = bundled
      statusNote = catalogUrl.isEmpty
        ? "Showing starter pack catalog (connect a GitHub / HTTPS catalog URL anytime)"
        : "Could not reach remote catalog — showing built-in pack catalog"
    }
  }

  public func downloadAndInstallPack(_ entry: PackCatalogEntry) async -> Result<WordDeck, Error> {
    if case .premium(let productId, _) = entry.priceModel, !billingProvider.isOwned(productId) {
      return .failure(NSError(domain: "Fictionary", code: 402, userInfo: [NSLocalizedDescriptionKey: "Unlock this pack first to download it."]))
    }
    downloadingPackIds.insert(entry.id)
    defer { downloadingPackIds.remove(entry.id) }

    do {
      let data: Data
      if entry.downloadUrl.hasPrefix("asset://packs/") {
        let fileName = String(entry.downloadUrl.dropFirst("asset://packs/".count))
        guard let bundledData = resourceLoader("packs", fileName) else {
          throw NSError(domain: "Fictionary", code: 404, userInfo: [NSLocalizedDescriptionKey: "Bundled pack \(fileName) not found."])
        }
        data = bundledData
      } else if let url = URL(string: entry.downloadUrl) {
        let (remoteData, resp) = try await URLSession.shared.data(from: url)
        guard let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
          throw NSError(domain: "Fictionary", code: 500, userInfo: [NSLocalizedDescriptionKey: "HTTP error downloading pack."])
        }
        data = remoteData
      } else {
        throw NSError(domain: "Fictionary", code: 400, userInfo: [NSLocalizedDescriptionKey: "Invalid pack download URL."])
      }

      return installFromData(data, overrideVersion: entry.version, overridePackId: entry.id)
    } catch {
      return .failure(error)
    }
  }

  public func importPackFromUrl(_ urlString: String) async -> Result<WordDeck, Error> {
    let clean = urlString.trimmingCharacters(in: .whitespacesAndNewlines)
    guard (clean.hasPrefix("https://") || clean.hasPrefix("http://")), let url = URL(string: clean) else {
      return .failure(NSError(domain: "Fictionary", code: 400, userInfo: [NSLocalizedDescriptionKey: "Enter a valid https:// link to a .json pack file."]))
    }
    do {
      let (data, resp) = try await URLSession.shared.data(from: url)
      guard let http = resp as? HTTPURLResponse, (200...299).contains(http.statusCode) else {
        throw NSError(domain: "Fictionary", code: 500, userInfo: [NSLocalizedDescriptionKey: "HTTP error importing pack."])
      }
      return installFromData(data)
    } catch {
      return .failure(error)
    }
  }

  public func importPackFromData(_ data: Data) -> Result<WordDeck, Error> {
    installFromData(data)
  }

  public func uninstallPack(_ packId: String) {
    deckRepository.uninstallDownloadedPack(packId)
  }

  public func serializeDeckAsPackData(_ deck: WordDeck) throws -> Data {
    var exportedDeck = deck
    exportedDeck.isBuiltIn = false
    exportedDeck.source = .downloaded
    let payload = ExtensionPackPayload(
      schemaVersion: 1,
      packId: deck.id,
      version: deck.packVersion,
      deck: exportedDeck
    )
    return try encoder.encode(payload)
  }

  private func installFromData(
    _ data: Data,
    overrideVersion: Int? = nil,
    overridePackId: String? = nil
  ) -> Result<WordDeck, Error> {
    do {
      let payload: ExtensionPackPayload
      if let p = try? decoder.decode(ExtensionPackPayload.self, from: data) {
        payload = p
      } else {
        let directDeck = try decoder.decode(WordDeck.self, from: data)
        payload = ExtensionPackPayload(packId: directDeck.id, version: directDeck.packVersion, deck: directDeck)
      }

      let cleanWords = payload.deck.words.filter {
        !$0.word.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
          !$0.trueDefinition.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
          $0.fakeDefinitions.contains { !$0.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty }
      }
      guard !cleanWords.isEmpty else {
        throw NSError(domain: "Fictionary", code: 422, userInfo: [NSLocalizedDescriptionKey: "Pack contains no valid word cards."])
      }

      let finalId = (overridePackId ?? payload.packId).isEmpty ? payload.deck.id : (overridePackId ?? payload.packId)
      var normalized = payload.deck
      normalized.id = finalId
      normalized.isBuiltIn = false
      normalized.source = .downloaded
      normalized.packVersion = overrideVersion ?? payload.version
      normalized.words = cleanWords.map { card in
        var c = card
        c.deckId = finalId
        return c
      }
      deckRepository.installDownloadedPack(normalized)
      return .success(normalized)
    } catch {
      return .failure(error)
    }
  }

  private static func bundleLoader(subdir: String, fileName: String) -> Data? {
    DeckRepository.loadBundledResource(subdir: subdir, fileName: fileName)
  }
}
