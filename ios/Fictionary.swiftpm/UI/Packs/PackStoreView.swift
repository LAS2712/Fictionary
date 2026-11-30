import SwiftUI
import UniformTypeIdentifiers

struct PackStoreView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @EnvironmentObject private var packStore: PackStoreRepository
  @EnvironmentObject private var billingProvider: LocalPreviewBillingProvider
  let strings: AppStrings

  @State private var selectedLangFilter: String? = nil
  @State private var showImportUrlAlert = false
  @State private var importUrlInput = ""
  @State private var showCatalogSettings = false
  @State private var catalogUrlInput = ""
  @State private var showFileImporter = false
  @State private var toastMessage: String?

  private var visiblePacks: [PackCatalogEntry] {
    packStore.catalog.packs.filter { entry in
      selectedLangFilter == nil || entry.languageCode.caseInsensitiveCompare(selectedLangFilter!) == .orderedSame
    }
  }

  var body: some View {
    List {
      Section {
        HStack(spacing: 10) {
          Button {
            showImportUrlAlert = true
          } label: {
            Label(strings.importFromUrl, systemImage: "link")
              .frame(maxWidth: .infinity)
          }
          .buttonStyle(.bordered)

          Button {
            showFileImporter = true
          } label: {
            Label(strings.importFromFile, systemImage: "doc.badge.plus")
              .frame(maxWidth: .infinity)
          }
          .buttonStyle(.bordered)
        }

        ScrollView(.horizontal, showsIndicators: false) {
          HStack(spacing: 8) {
            langFilterChip(strings.allLanguagesChip, code: nil)
            ForEach(AppLanguage.allCases) { lang in
              langFilterChip("\(lang.flag) \(lang.nativeName)", code: lang.code)
            }
          }
          .padding(.vertical, 4)
        }

        if let note = packStore.statusNote {
          Text(note).font(.caption).foregroundStyle(.secondary)
        }
        if let toast = toastMessage {
          Text(toast).font(.caption.weight(.bold)).foregroundStyle(PartyTheme.mintEmeraldDark)
        }
      }

      if packStore.isLoadingCatalog {
        Section {
          HStack { Spacer(); ProgressView(); Spacer() }
        }
      } else {
        Section {
          ForEach(visiblePacks) { entry in
            packCard(entry)
          }
        }
      }
    }
    .navigationTitle(strings.packStoreHeader)
    .toolbar {
      ToolbarItemGroup(placement: .primaryAction) {
        Button {
          catalogUrlInput = packStore.catalogUrl
          showCatalogSettings = true
        } label: {
          Image(systemName: "gearshape")
        }
        .accessibilityLabel(strings.catalogUrlSettings)
        Button {
          Task { await packStore.refreshCatalog() }
        } label: {
          Image(systemName: "arrow.clockwise")
        }
        .keyboardShortcut("r", modifiers: .command)
        .accessibilityLabel(strings.packStoreHeader)
      }
    }
    .task {
      await packStore.refreshCatalog()
    }
    .alert(strings.importFromUrl, isPresented: $showImportUrlAlert) {
      TextField("https://example.com/pack.fictpack.json", text: $importUrlInput)
      Button(strings.cancel, role: .cancel) {}
      Button(strings.downloadPack) {
        let url = importUrlInput
        importUrlInput = ""
        Task {
          let res = await packStore.importPackFromUrl(url)
          switch res {
          case .success(let d): toastMessage = strings.packInstalledMsg(d.name)
          case .failure(let e): toastMessage = e.localizedDescription
          }
        }
      }
    }
    .alert(strings.catalogUrlSettings, isPresented: $showCatalogSettings) {
      TextField("https://yourname.github.io/fictionary/catalog.json", text: $catalogUrlInput)
      Button(strings.cancel, role: .cancel) {}
      Button(strings.save) {
        packStore.setCatalogUrl(catalogUrlInput)
        Task { await packStore.refreshCatalog() }
      }
    }
    .fileImporter(isPresented: $showFileImporter, allowedContentTypes: [.json]) { result in
      if case .success(let url) = result {
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }
        if let data = try? Data(contentsOf: url) {
          let res = packStore.importPackFromData(data)
          switch res {
          case .success(let d): toastMessage = strings.packInstalledMsg(d.name)
          case .failure(let e): toastMessage = e.localizedDescription
          }
        }
      }
    }
  }

  private func langFilterChip(_ title: String, code: String?) -> some View {
    let selected = selectedLangFilter == code
    return Button(title) { selectedLangFilter = code }
      .font(.caption.weight(.bold))
      .padding(.horizontal, 12)
      .padding(.vertical, 6)
      .background(Capsule().fill(selected ? PartyTheme.electricViolet : Color(.tertiarySystemFill)))
      .foregroundStyle(selected ? .white : .primary)
      .buttonStyle(.plain)
  }

  private func packCard(_ entry: PackCatalogEntry) -> some View {
    let accent = PartyTheme.partyColor(entry.accentColorIndex)
    let lang = AppLanguage.fromCode(entry.languageCode)
    let installedVersion = deckRepo.installedPackVersion(packId: entry.id)
    let isDownloading = packStore.downloadingPackIds.contains(entry.id)
    let isPremiumLocked: Bool = {
      if case .premium(let productId, _) = entry.priceModel {
        return !billingProvider.isOwned(productId)
      }
      return false
    }()

    return VStack(alignment: .leading, spacing: 10) {
      HStack(spacing: 12) {
        Text(entry.emoji)
          .font(.title2)
          .frame(width: 48, height: 48)
          .background(RoundedRectangle(cornerRadius: 14).fill(accent.opacity(0.18)))

        VStack(alignment: .leading, spacing: 3) {
          HStack(spacing: 6) {
            Text("\(lang.flag) \(lang.nativeName)")
              .font(.caption2.weight(.bold))
              .foregroundStyle(accent)
            switch entry.priceModel {
            case .free:
              Text(strings.freeBadge)
                .font(.caption2.weight(.bold))
                .foregroundStyle(PartyTheme.mintEmeraldDark)
                .padding(.horizontal, 6)
                .padding(.vertical, 2)
                .background(Capsule().fill(PartyTheme.mintEmeraldLight))
            case .premium(_, let price):
              Text(billingProvider.isBetaPreviewMode ? "BETA FREE" : price)
                .font(.caption2.weight(.bold))
                .foregroundStyle(billingProvider.isBetaPreviewMode ? PartyTheme.electricViolet : PartyTheme.sunnyAmberDark)
                .padding(.horizontal, 6)
                .padding(.vertical, 2)
                .background(Capsule().fill(billingProvider.isBetaPreviewMode ? PartyTheme.electricVioletLight : PartyTheme.sunnyAmberLight))
            }
          }
          Text(entry.name).font(.headline)
          Text("\(strings.wordCountLabel(entry.wordCount)) • v\(entry.version)")
            .font(.caption)
            .foregroundStyle(.secondary)
        }
      }

      Text(entry.description)
        .font(.caption)
        .foregroundStyle(.secondary)

      HStack {
        if isDownloading {
          ProgressView().frame(maxWidth: .infinity)
        } else if isPremiumLocked, case .premium(let productId, let price) = entry.priceModel {
          Button {
            Task {
              _ = await packStore.billingProvider.purchase(productId)
              let res = await packStore.downloadAndInstallPack(entry)
              if case .success(let d) = res { toastMessage = strings.packInstalledMsg(d.name) }
            }
          } label: {
            Label(strings.unlockPremium(price), systemImage: "lock.fill")
              .frame(maxWidth: .infinity)
          }
          .buttonStyle(.borderedProminent)
          .tint(PartyTheme.sunnyAmber)
          .foregroundStyle(Color(hex: 0x2B1B00))
        } else if let ver = installedVersion, ver < entry.version {
          Button {
            Task {
              let res = await packStore.downloadAndInstallPack(entry)
              if case .success(let d) = res { toastMessage = strings.packInstalledMsg(d.name) }
            }
          } label: {
            Label(strings.updatePack, systemImage: "arrow.down.circle")
              .frame(maxWidth: .infinity)
          }
          .buttonStyle(.borderedProminent)
        } else if installedVersion != nil {
          Label(strings.installedBadge, systemImage: "checkmark.circle.fill")
            .font(.subheadline.weight(.bold))
            .foregroundStyle(PartyTheme.mintEmeraldDark)
            .frame(maxWidth: .infinity)
            .padding(.vertical, 8)
            .background(RoundedRectangle(cornerRadius: 12).fill(PartyTheme.mintEmeraldLight))

          Button(role: .destructive) {
            packStore.uninstallPack(entry.id)
          } label: {
            Image(systemName: "trash")
          }
          .buttonStyle(.borderless)
        } else {
          Button {
            Task {
              let res = await packStore.downloadAndInstallPack(entry)
              switch res {
              case .success(let d): toastMessage = strings.packInstalledMsg(d.name)
              case .failure(let e): toastMessage = e.localizedDescription
              }
            }
          } label: {
            Label(strings.downloadPack, systemImage: "icloud.and.arrow.down")
              .frame(maxWidth: .infinity)
          }
          .buttonStyle(.borderedProminent)
          .tint(accent)
        }
      }
    }
    .padding(.vertical, 6)
  }
}

#if DEBUG
struct PackStoreView_Previews: PreviewProvider {
  static var previews: some View {
    let repo = PreviewData.makeDeckRepo()
    let billing = PreviewData.makeBillingProvider()
    let store = PreviewData.makePackStore()
    NavigationStack {
      PackStoreView(strings: .english)
    }
    .environmentObject(repo)
    .environmentObject(billing)
    .environmentObject(store)
    .previewDisplayName("Extension Packs")
  }
}
#endif
