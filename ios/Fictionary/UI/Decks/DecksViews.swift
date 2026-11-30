import SwiftUI
import UniformTypeIdentifiers

struct FictPackDocument: FileDocument {
  static var readableContentTypes: [UTType] { [.json] }
  var data: Data

  init(data: Data) { self.data = data }

  init(configuration: ReadConfiguration) throws {
    self.data = configuration.file.regularFileContents ?? Data()
  }

  func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
    FileWrapper(regularFileWithContents: data)
  }
}

struct DecksView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  let strings: AppStrings
  let onOpenDeck: (String) -> Void
  let onOpenPackStore: () -> Void

  @State private var selectedLangFilter: String?
  @State private var showCreateDeck = false
  @State private var newName = ""
  @State private var newDesc = ""
  @State private var newEmoji = "✨"
  @State private var newColor = 0

  private var filteredDecks: [WordDeck] {
    let filter = selectedLangFilter
    return deckRepo.allDecks.filter { filter == nil || $0.languageCode == filter }
  }

  var body: some View {
    List {
      Section {
        ScrollView(.horizontal, showsIndicators: false) {
          HStack(spacing: 8) {
            langChip(title: strings.allLanguagesChip, code: nil)
            ForEach(AppLanguage.allCases) { lang in
              langChip(title: "\(lang.flag) \(lang.nativeName)", code: lang.code)
            }
          }
          .padding(.vertical, 4)
        }
      }

      let custom = filteredDecks.filter { $0.source == .custom }
      if !custom.isEmpty {
        Section(strings.yourCustomDecks) {
          ForEach(custom) { deck in deckRow(deck) }
        }
      }

      let downloaded = filteredDecks.filter { $0.source == .downloaded }
      if !downloaded.isEmpty {
        Section(strings.downloadedPacksSection) {
          ForEach(downloaded) { deck in deckRow(deck) }
        }
      }

      let builtIn = filteredDecks.filter { $0.source == .builtIn }
      Section(strings.builtInDecksSection(builtIn.reduce(0) { $0 + $1.words.count })) {
        ForEach(builtIn) { deck in deckRow(deck) }
      }
    }
    .navigationTitle(strings.decksScreenTitle)
    .onAppear {
      if selectedLangFilter == nil {
        selectedLangFilter = deckRepo.appLanguage.code
      }
    }
    .toolbar {
      ToolbarItemGroup(placement: .primaryAction) {
        Button(action: onOpenPackStore) {
          Image(systemName: "arrow.down.circle.fill")
        }
        .accessibilityLabel(strings.packStoreTitle)
        Button { showCreateDeck = true } label: {
          Image(systemName: "plus")
        }
        .keyboardShortcut("n", modifiers: .command)
        .accessibilityLabel(strings.newCustomDeck)
      }
    }
    .sheet(isPresented: $showCreateDeck) {
      createDeckSheet
    }
  }

  private func langChip(title: String, code: String?) -> some View {
    let selected = selectedLangFilter == code
    return Button(title) { selectedLangFilter = code }
      .font(.caption.weight(.bold))
      .padding(.horizontal, 12)
      .padding(.vertical, 7)
      .background(Capsule().fill(selected ? PartyTheme.electricViolet : Color(.tertiarySystemFill)))
      .foregroundStyle(selected ? .white : .primary)
      .buttonStyle(.plain)
  }

  private func deckRow(_ deck: WordDeck) -> some View {
    let accent = PartyTheme.partyColor(deck.accentColorIndex)
    let lang = AppLanguage.fromCode(deck.languageCode)
    return HStack(spacing: 12) {
      Button { onOpenDeck(deck.id) } label: {
        HStack(spacing: 12) {
          Text(deck.emoji)
            .font(.title2)
            .frame(width: 44, height: 44)
            .background(RoundedRectangle(cornerRadius: 12).fill(accent.opacity(0.18)))
          VStack(alignment: .leading, spacing: 3) {
            HStack(spacing: 6) {
              Text(deck.name).font(.headline).foregroundStyle(.primary)
              if deck.source == .custom {
                Text(strings.customBadge).font(.caption2.weight(.bold)).foregroundStyle(accent)
              } else if deck.source == .downloaded {
                Text(strings.packBadge).font(.caption2.weight(.bold)).foregroundStyle(PartyTheme.mintEmeraldDark)
              }
            }
            Text("\(lang.flag) \(strings.wordCountLabel(deck.words.count))")
              .font(.caption.weight(.semibold))
              .foregroundStyle(accent)
          }
          Spacer()
        }
      }
      .buttonStyle(.plain)

      Toggle(
        "",
        isOn: Binding(
          get: { deckRepo.activeDeckIds.contains(deck.id) },
          set: { _ in deckRepo.toggleDeckActive(deck.id) }
        )
      )
      .labelsHidden()
    }
  }

  private var createDeckSheet: some View {
    NavigationStack {
      Form {
        TextField("Deck Name", text: $newName)
        TextField("Description", text: $newDesc)
        Picker("Icon", selection: $newEmoji) {
          ForEach(PartyTheme.deckEmojis, id: \.self) { e in Text(e).tag(e) }
        }
        Picker("Color", selection: $newColor) {
          ForEach(0..<PartyTheme.palette.count, id: \.self) { i in Text("Color #\(i + 1)").tag(i) }
        }
      }
      .navigationTitle(strings.newCustomDeck)
      .toolbar {
        ToolbarItem(placement: .cancellationAction) {
          Button(strings.cancel) { showCreateDeck = false }
        }
        ToolbarItem(placement: .confirmationAction) {
          Button(strings.save) {
            let created = deckRepo.createCustomDeck(name: newName, description: newDesc, emoji: newEmoji, accentColorIndex: newColor)
            newName = ""; newDesc = ""
            showCreateDeck = false
            onOpenDeck(created.id)
          }
          .disabled(newName.trimmingCharacters(in: .whitespaces).isEmpty)
        }
      }
    }
  }
}

struct DeckDetailView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @EnvironmentObject private var packStore: PackStoreRepository
  @Environment(\.dismiss) private var dismiss

  let deckId: String
  let strings: AppStrings

  @State private var revealSpoilers = false
  @State private var showWordEditor = false
  @State private var editingWord: WordCard?
  @State private var showExporter = false
  @State private var exportDoc: FictPackDocument?

  var body: some View {
    if let deck = deckRepo.getDeck(id: deckId) {
      let isEditable = deck.source == .custom
      let isDownloaded = deck.source == .downloaded
      let lang = AppLanguage.fromCode(deck.languageCode)

      List {
        Section {
          VStack(alignment: .leading, spacing: 6) {
            Text(deck.description).font(.subheadline)
            Text("\(lang.flag) \(lang.nativeName) • \(strings.wordCountLabel(deck.words.count))")
              .font(.caption.weight(.bold))
              .foregroundStyle(PartyTheme.partyColor(deck.accentColorIndex))
          }
        }

        if !isEditable && !revealSpoilers {
          Section {
            VStack(spacing: 10) {
              Text("🙈").font(.system(size: 40))
              Text(strings.spoilerShieldTitle).font(.headline)
              Text(strings.spoilerShieldBody).font(.caption).foregroundStyle(.secondary).multilineTextAlignment(.center)
              Button(strings.peekAtWords(deck.words.count)) { revealSpoilers = true }
                .buttonStyle(.bordered)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
          }
        } else {
          if !isEditable {
            Section {
              Button(strings.hideSpoilers) { revealSpoilers = false }
            }
          }
          Section {
            ForEach(deck.words) { card in
              VStack(alignment: .leading, spacing: 6) {
                HStack {
                  Text(card.word).font(.headline)
                  Spacer()
                  if isEditable {
                    Button {
                      editingWord = card
                      showWordEditor = true
                    } label: {
                      Image(systemName: "pencil")
                    }
                    .buttonStyle(.borderless)
                  }
                }
                Text("\(card.partOfSpeech)\(card.pronunciation.isEmpty ? "" : " • \(card.pronunciation)")")
                  .font(.caption)
                  .foregroundStyle(.secondary)
                Text(card.trueDefinition)
                  .font(.subheadline.weight(.medium))
                  .foregroundStyle(PartyTheme.mintEmeraldDark)
                Text("\(card.fakeDefinitions.count) \(strings.bluffLabel)")
                  .font(.caption2)
                  .foregroundStyle(.secondary)
              }
              .padding(.vertical, 4)
            }
            .onDelete { offsets in
              guard isEditable else { return }
              for idx in offsets {
                deckRepo.deleteWordFromCustomDeck(deckId: deck.id, wordId: deck.words[idx].id)
              }
            }
          }
        }
      }
      .navigationTitle("\(deck.emoji) \(deck.name)")
      .toolbar {
        ToolbarItemGroup(placement: .primaryAction) {
          if isEditable {
            if !deck.words.isEmpty {
              Button {
                if let data = try? packStore.serializeDeckAsPackData(deck) {
                  exportDoc = FictPackDocument(data: data)
                  showExporter = true
                }
              } label: {
                Image(systemName: "square.and.arrow.up")
              }
              .accessibilityLabel(strings.exportPack)
            }
            Button {
              editingWord = nil
              showWordEditor = true
            } label: {
              Image(systemName: "plus")
            }
            .keyboardShortcut("n", modifiers: .command)
            .accessibilityLabel(strings.addWordCard)
          }
          if isEditable || isDownloaded {
            Button(role: .destructive) {
              if isDownloaded {
                deckRepo.uninstallDownloadedPack(deck.id)
              } else {
                deckRepo.deleteCustomDeck(deck.id)
              }
              dismiss()
            } label: {
              Image(systemName: "trash")
            }
            .accessibilityLabel(strings.delete)
          }
        }
      }
      .sheet(isPresented: $showWordEditor) {
        WordEditorSheet(deckId: deck.id, initialCard: editingWord, strings: strings)
      }
      .fileExporter(
        isPresented: $showExporter,
        document: exportDoc,
        contentType: .json,
        defaultFilename: "\(deck.id).fictpack.json"
      ) { _ in }
    }
  }
}

private struct WordEditorSheet: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @Environment(\.dismiss) private var dismiss

  let deckId: String
  let initialCard: WordCard?
  let strings: AppStrings

  @State private var word = ""
  @State private var partOfSpeech = "noun"
  @State private var pronunciation = ""
  @State private var trueDef = ""
  @State private var fakeDefs: [String] = ["", "", ""]

  var body: some View {
    NavigationStack {
      Form {
        Section {
          TextField("Word *", text: $word)
          Picker("Part of speech", selection: $partOfSpeech) {
            ForEach(["noun", "verb", "adjective", "adverb"], id: \.self) { Text($0).tag($0) }
          }
          TextField("Pronunciation (optional)", text: $pronunciation)
          TextField("\(strings.truthLabel) *", text: $trueDef, axis: .vertical)
        }
        Section(strings.bluffLabel) {
          ForEach(fakeDefs.indices, id: \.self) { idx in
            TextField("\(strings.bluffLabel) #\(idx + 1)", text: $fakeDefs[idx], axis: .vertical)
          }
          if fakeDefs.count < 6 {
            Button("+ \(strings.bluffLabel)") { fakeDefs.append("") }
          }
        }
      }
      .navigationTitle(strings.addWordCard)
      .onAppear {
        if let card = initialCard {
          word = card.word
          partOfSpeech = card.partOfSpeech
          pronunciation = card.pronunciation
          trueDef = card.trueDefinition
          fakeDefs = card.fakeDefinitions.count >= 2 ? card.fakeDefinitions : (card.fakeDefinitions + ["", ""])
        }
      }
      .toolbar {
        ToolbarItem(placement: .cancellationAction) {
          Button(strings.cancel) { dismiss() }
        }
        ToolbarItem(placement: .confirmationAction) {
          Button(strings.save) {
            deckRepo.upsertWordInCustomDeck(
              deckId: deckId,
              wordId: initialCard?.id,
              word: word,
              partOfSpeech: partOfSpeech,
              pronunciation: pronunciation,
              trueDefinition: trueDef,
              fakeDefinitions: fakeDefs
            )
            dismiss()
          }
          .disabled(word.trimmingCharacters(in: .whitespaces).isEmpty || trueDef.trimmingCharacters(in: .whitespaces).isEmpty || !fakeDefs.contains { !$0.trimmingCharacters(in: .whitespaces).isEmpty })
        }
      }
    }
  }
}

#if DEBUG
struct DecksViews_Previews: PreviewProvider {
  static var previews: some View {
    NavigationStack {
      DecksView(strings: .english, onOpenDeck: { _ in }, onOpenPackStore: {})
    }
    .environmentObject(PreviewData.makeDeckRepo())
    .previewDisplayName("Word Decks")
  }
}
#endif
