import Foundation
import Combine

@MainActor
public final class DeckRepository: ObservableObject {
  public static let baseDeckNames = [
    "base_en_everyday",
    "base_en_curiosities",
    "base_he_treasures",
    "base_he_gems",
    "base_de_curiosities",
    "base_de_folklore",
  ]

  private let storageDir: URL
  private let resourceLoader: (String, String) -> Data?
  private let encoder: JSONEncoder = {
    let e = JSONEncoder()
    e.outputFormatting = [.prettyPrinted, .sortedKeys]
    return e
  }()
  private let decoder = JSONDecoder()

  @Published public private(set) var appLanguage: AppLanguage = .english
  @Published public private(set) var builtInDecks: [WordDeck] = []
  @Published public private(set) var downloadedDecks: [WordDeck] = []
  @Published public private(set) var customDecks: [WordDeck] = []
  @Published public private(set) var activeDeckIds: Set<String> = []

  private var playedWordHistory: [String] = []

  private var customDecksFile: URL { storageDir.appendingPathComponent("fictionary_custom_decks.json") }
  private var activeDecksFile: URL { storageDir.appendingPathComponent("fictionary_active_decks.json") }
  private var playedWordsFile: URL { storageDir.appendingPathComponent("fictionary_played_words.json") }
  private var languageFile: URL { storageDir.appendingPathComponent("fictionary_language.txt") }
  private var downloadedPacksDir: URL { storageDir.appendingPathComponent("downloaded_packs", isDirectory: true) }

  public var allDecks: [WordDeck] {
    builtInDecks + downloadedDecks + customDecks
  }

  public init(
    storageDir: URL? = nil,
    resourceLoader: ((String, String) -> Data?)? = nil
  ) {
    let baseDir = storageDir ?? Self.defaultStorageDir()
    self.storageDir = baseDir
    self.resourceLoader = resourceLoader ?? Self.bundleResourceLoader
    try? FileManager.default.createDirectory(at: baseDir, withIntermediateDirectories: true)

    self.builtInDecks = Self.loadBuiltInDecks(using: self.resourceLoader, decoder: decoder)
    self.appLanguage = loadLanguage()
    self.downloadedDecks = loadDownloadedDecks()
    self.customDecks = loadCustomDecks()
    self.playedWordHistory = loadPlayedWords()
    self.activeDeckIds = loadActiveDeckIds(for: self.appLanguage)
  }

  public func defaultSelectedIds(for language: AppLanguage) -> Set<String> {
    let matching = Set(builtInDecks.filter { $0.languageCode == language.code }.map(\.id))
    return matching.isEmpty ? Set(builtInDecks.map(\.id)) : matching
  }

  public func getDeck(id: String) -> WordDeck? {
    allDecks.first { $0.id == id }
  }

  public func installedPackVersion(packId: String) -> Int? {
    downloadedDecks.first { $0.id == packId }?.packVersion
  }

  public func setAppLanguage(_ language: AppLanguage) {
    guard appLanguage != language else { return }
    appLanguage = language
    try? language.code.write(to: languageFile, atomically: true, encoding: .utf8)

    let matching = Set(allDecks.filter { $0.languageCode == language.code && !$0.words.isEmpty }.map(\.id))
    activeDeckIds = matching.isEmpty ? defaultSelectedIds(for: language) : matching
    saveActiveDeckIds(activeDeckIds)
  }

  public func toggleDeckActive(_ deckId: String) {
    if activeDeckIds.contains(deckId) {
      if activeDeckIds.count > 1 {
        activeDeckIds.remove(deckId)
      }
    } else {
      activeDeckIds.insert(deckId)
    }
    saveActiveDeckIds(activeDeckIds)
  }

  public func getWords(for deckIds: Set<String>) -> [WordCard] {
    let cards = allDecks.filter { deckIds.contains($0.id) }.flatMap(\.words)
    if !cards.isEmpty { return cards }
    let langCards = allDecks.filter { $0.languageCode == appLanguage.code }.flatMap(\.words)
    return langCards.isEmpty ? builtInDecks.flatMap(\.words) : langCards
  }

  public func installDownloadedPack(_ deck: WordDeck) {
    var normalized = deck
    normalized.isBuiltIn = false
    normalized.source = .downloaded

    try? FileManager.default.createDirectory(at: downloadedPacksDir, withIntermediateDirectories: true)
    let file = downloadedPacksDir.appendingPathComponent("\(normalized.id).json")
    if let data = try? encoder.encode(normalized) {
      try? data.write(to: file, options: .atomic)
    }

    downloadedDecks.removeAll { $0.id == normalized.id }
    downloadedDecks.append(normalized)
    downloadedDecks.sort { $0.name < $1.name }

    if normalized.languageCode == appLanguage.code {
      activeDeckIds.insert(normalized.id)
      saveActiveDeckIds(activeDeckIds)
    }
  }

  public func uninstallDownloadedPack(_ packId: String) {
    let file = downloadedPacksDir.appendingPathComponent("\(packId).json")
    try? FileManager.default.removeItem(at: file)
    downloadedDecks.removeAll { $0.id == packId }
    activeDeckIds.remove(packId)
    if activeDeckIds.isEmpty {
      activeDeckIds = defaultSelectedIds(for: appLanguage)
    }
    saveActiveDeckIds(activeDeckIds)
  }

  @discardableResult
  public func createCustomDeck(
    name: String,
    description: String,
    emoji: String,
    accentColorIndex: Int,
    languageCode: String? = nil
  ) -> WordDeck {
    let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
    let deck = WordDeck(
      id: "custom_\(UUID().uuidString.prefix(8).lowercased())",
      name: trimmed.isEmpty ? "My Custom Deck" : trimmed,
      description: description.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        ? "Custom party deck"
        : description.trimmingCharacters(in: .whitespacesAndNewlines),
      emoji: emoji.isEmpty ? "✨" : emoji,
      accentColorIndex: accentColorIndex,
      isBuiltIn: false,
      words: [],
      languageCode: languageCode ?? appLanguage.code,
      source: .custom,
      packVersion: 1
    )
    customDecks.append(deck)
    saveCustomDecks()
    activeDeckIds.insert(deck.id)
    saveActiveDeckIds(activeDeckIds)
    return deck
  }

  public func deleteCustomDeck(_ deckId: String) {
    customDecks.removeAll { $0.id == deckId }
    saveCustomDecks()
    activeDeckIds.remove(deckId)
    if activeDeckIds.isEmpty {
      activeDeckIds = defaultSelectedIds(for: appLanguage)
    }
    saveActiveDeckIds(activeDeckIds)
  }

  public func upsertWordInCustomDeck(
    deckId: String,
    wordId: String?,
    word: String,
    partOfSpeech: String,
    pronunciation: String,
    trueDefinition: String,
    fakeDefinitions: [String]
  ) {
    let cleanWord = word.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanTrue = trueDefinition.trimmingCharacters(in: .whitespacesAndNewlines)
    let cleanFakes = fakeDefinitions
      .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
      .filter { !$0.isEmpty }
    guard !cleanWord.isEmpty, !cleanTrue.isEmpty, !cleanFakes.isEmpty else { return }
    guard let idx = customDecks.firstIndex(where: { $0.id == deckId && $0.source == .custom }) else { return }

    let card = WordCard(
      id: wordId ?? "cw_\(UUID().uuidString.prefix(8).lowercased())",
      word: cleanWord,
      partOfSpeech: partOfSpeech.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "noun" : partOfSpeech,
      pronunciation: pronunciation.trimmingCharacters(in: .whitespacesAndNewlines),
      trueDefinition: cleanTrue,
      fakeDefinitions: cleanFakes,
      deckId: deckId
    )

    if let wIdx = customDecks[idx].words.firstIndex(where: { $0.id == card.id }) {
      customDecks[idx].words[wIdx] = card
    } else {
      customDecks[idx].words.append(card)
    }
    saveCustomDecks()
  }

  public func deleteWordFromCustomDeck(deckId: String, wordId: String) {
    guard let idx = customDecks.firstIndex(where: { $0.id == deckId && $0.source == .custom }) else { return }
    customDecks[idx].words.removeAll { $0.id == wordId }
    saveCustomDecks()
  }

  public func getPlayedWordIds() -> Set<String> {
    Set(playedWordHistory)
  }

  public func getLastPlayedWordId() -> String? {
    playedWordHistory.last
  }

  public func recordWordPlayed(_ wordId: String, availablePoolIds: Set<String> = []) {
    if !availablePoolIds.isEmpty && availablePoolIds.allSatisfy({ playedWordHistory.contains($0) }) {
      playedWordHistory.removeAll()
    }
    playedWordHistory.removeAll { $0 == wordId }
    playedWordHistory.append(wordId)
    if let data = try? encoder.encode(playedWordHistory) {
      try? data.write(to: playedWordsFile, options: .atomic)
    }
  }

  // MARK: - Persistence helpers

  private static func defaultStorageDir() -> URL {
    let urls = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)
    return (urls.first ?? FileManager.default.temporaryDirectory).appendingPathComponent("Fictionary", isDirectory: true)
  }

  private static func candidateBundles() -> [Bundle] {
    var bundles: [Bundle] = [Bundle.main]
    // Safely discover any embedded SwiftPM *.bundle without invoking SwiftPM's synthesized
    // `Bundle.module` (which calls fatalError in Swift Playgrounds on iPad!).
    if let resourceURL = Bundle.main.resourceURL,
       let entries = try? FileManager.default.contentsOfDirectory(
         at: resourceURL,
         includingPropertiesForKeys: nil
       ) {
      for url in entries where url.pathExtension == "bundle" {
        if let subBundle = Bundle(url: url),
           !bundles.contains(where: { $0.bundleURL == subBundle.bundleURL }) {
          bundles.append(subBundle)
        }
      }
    }
    let classBundle = Bundle(for: DeckRepository.self)
    if !bundles.contains(where: { $0.bundleURL == classBundle.bundleURL }) {
      bundles.append(classBundle)
    }
    return bundles
  }

  public static func loadBundledResource(subdir: String, fileName: String) -> Data? {
    let baseName = (fileName as NSString).deletingPathExtension
    let ext = (fileName as NSString).pathExtension

    for bundle in candidateBundles() {
      if let root = bundle.resourceURL {
        let directCandidates = [
          root.appendingPathComponent(subdir).appendingPathComponent(fileName),
          root.appendingPathComponent("Resources").appendingPathComponent(subdir).appendingPathComponent(fileName),
          root.appendingPathComponent("Resources").appendingPathComponent(fileName),
          root.appendingPathComponent(fileName),
        ]
        for candidate in directCandidates {
          if let data = try? Data(contentsOf: candidate) {
            return data
          }
        }
      }
      if let url = bundle.url(forResource: baseName, withExtension: ext, subdirectory: subdir),
         let data = try? Data(contentsOf: url) {
        return data
      }
      if let url = bundle.url(forResource: baseName, withExtension: ext, subdirectory: "Resources/\(subdir)"),
         let data = try? Data(contentsOf: url) {
        return data
      }
      if let url = bundle.url(forResource: baseName, withExtension: ext),
         let data = try? Data(contentsOf: url) {
        return data
      }
    }
    return nil
  }

  public func resetLocalUserData() {
    customDecks = []
    downloadedDecks = []
    playedWordHistory = []
    activeDeckIds = defaultSelectedIds(for: appLanguage)
    try? FileManager.default.removeItem(at: customDecksFile)
    try? FileManager.default.removeItem(at: activeDecksFile)
    try? FileManager.default.removeItem(at: playedWordsFile)
    try? FileManager.default.removeItem(at: downloadedPacksDir)
  }

  private static func bundleResourceLoader(subdir: String, fileName: String) -> Data? {
    loadBundledResource(subdir: subdir, fileName: fileName)
  }

  private static func loadBuiltInDecks(
    using loader: (String, String) -> Data?,
    decoder: JSONDecoder
  ) -> [WordDeck] {
    let loaded: [WordDeck] = baseDeckNames.compactMap { name in
      guard let data = loader("base_decks", "\(name).json"),
            var deck = try? decoder.decode(WordDeck.self, from: data) else {
        return nil
      }
      deck.isBuiltIn = true
      deck.source = .builtIn
      return deck
    }
    return loaded.isEmpty ? FallbackStarterDecks.all : loaded
  }

  private func loadLanguage() -> AppLanguage {
    guard let code = try? String(contentsOf: languageFile, encoding: .utf8) else { return .english }
    return AppLanguage.fromCode(code.trimmingCharacters(in: .whitespacesAndNewlines))
  }

  private func loadCustomDecks() -> [WordDeck] {
    guard let data = try? Data(contentsOf: customDecksFile),
          let decoded = try? decoder.decode([WordDeck].self, from: data) else {
      return []
    }
    return decoded.map { d in
      var copy = d
      copy.isBuiltIn = false
      copy.source = .custom
      return copy
    }
  }

  private func saveCustomDecks() {
    if let data = try? encoder.encode(customDecks) {
      try? data.write(to: customDecksFile, options: .atomic)
    }
  }

  private func loadDownloadedDecks() -> [WordDeck] {
    guard let files = try? FileManager.default.contentsOfDirectory(
      at: downloadedPacksDir,
      includingPropertiesForKeys: nil
    ) else { return [] }
    return files
      .filter { $0.pathExtension.lowercased() == "json" }
      .compactMap { url -> WordDeck? in
        guard let data = try? Data(contentsOf: url),
              var deck = try? decoder.decode(WordDeck.self, from: data) else {
          return nil
        }
        deck.isBuiltIn = false
        deck.source = .downloaded
        return deck
      }
      .sorted { $0.name < $1.name }
  }

  private func loadActiveDeckIds(for language: AppLanguage) -> Set<String> {
    guard let data = try? Data(contentsOf: activeDecksFile),
          let list = try? decoder.decode([String].self, from: data),
          !list.isEmpty else {
      return defaultSelectedIds(for: language)
    }
    let valid = Set(allDecks.map(\.id))
    let filtered = Set(list).intersection(valid)
    return filtered.isEmpty ? defaultSelectedIds(for: language) : filtered
  }

  private func saveActiveDeckIds(_ ids: Set<String>) {
    if let data = try? encoder.encode(Array(ids)) {
      try? data.write(to: activeDecksFile, options: .atomic)
    }
  }

  private func loadPlayedWords() -> [String] {
    guard let data = try? Data(contentsOf: playedWordsFile),
          let list = try? decoder.decode([String].self, from: data) else {
      return []
    }
    return list
  }
}
