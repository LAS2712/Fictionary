import SwiftUI

enum AppRoute: Hashable {
  case singlePhoneSetup
  case singlePhoneGame
  case multiPhone
  case decks
  case deckDetail(String)
  case packStore
}

@MainActor
final class AppDependencies: ObservableObject {
  let deckRepo: DeckRepository
  let billingProvider: LocalPreviewBillingProvider
  let packStore: PackStoreRepository

  init(
    deckRepo: DeckRepository? = nil,
    billingProvider: LocalPreviewBillingProvider? = nil,
    packStore: PackStoreRepository? = nil
  ) {
    let repo = deckRepo ?? DeckRepository()
    let billing = billingProvider ?? LocalPreviewBillingProvider()
    let store = packStore ?? PackStoreRepository(deckRepository: repo, billingProvider: billing)
    self.deckRepo = repo
    self.billingProvider = billing
    self.packStore = store
  }
}

struct ContentView: View {
  @StateObject private var deps: AppDependencies
  @StateObject private var singlePhoneVM = SinglePhoneViewModel()
  @StateObject private var multiPhoneVM = MultiPhoneViewModel()
  @State private var path: [AppRoute] = []

  init(dependencies: @autoclosure @escaping () -> AppDependencies = AppDependencies()) {
    _deps = StateObject(wrappedValue: dependencies())
  }

  var body: some View {
    RootNavigationHost(
      deckRepo: deps.deckRepo,
      billingProvider: deps.billingProvider,
      packStore: deps.packStore,
      singlePhoneVM: singlePhoneVM,
      multiPhoneVM: multiPhoneVM,
      path: $path
    )
  }
}

private struct RootNavigationHost: View {
  @ObservedObject var deckRepo: DeckRepository
  @ObservedObject var billingProvider: LocalPreviewBillingProvider
  @ObservedObject var packStore: PackStoreRepository
  @ObservedObject var singlePhoneVM: SinglePhoneViewModel
  @ObservedObject var multiPhoneVM: MultiPhoneViewModel
  @Binding var path: [AppRoute]

  var body: some View {
    let strings = AppStrings.forLanguage(deckRepo.appLanguage)
    let direction: LayoutDirection = deckRepo.appLanguage.isRtl ? .rightToLeft : .leftToRight

    NavigationStack(path: $path) {
      HomeView(
        strings: strings,
        onSinglePhone: { path.append(.singlePhoneSetup) },
        onMultiPhone: { path.append(.multiPhone) },
        onDecks: { path.append(.decks) },
        onPackStore: { path.append(.packStore) }
      )
      .navigationDestination(for: AppRoute.self) { route in
        switch route {
        case .singlePhoneSetup:
          SinglePhoneSetupView(
            viewModel: singlePhoneVM,
            strings: strings,
            onStartGame: { path.append(.singlePhoneGame) }
          )
        case .singlePhoneGame:
          SinglePhoneGameView(
            viewModel: singlePhoneVM,
            strings: strings,
            onExitGame: { path.removeAll() }
          )
        case .multiPhone:
          MultiPhoneView(
            viewModel: multiPhoneVM,
            strings: strings
          )
        case .decks:
          DecksView(
            strings: strings,
            onOpenDeck: { id in path.append(.deckDetail(id)) },
            onOpenPackStore: { path.append(.packStore) }
          )
        case .deckDetail(let deckId):
          DeckDetailView(
            deckId: deckId,
            strings: strings
          )
        case .packStore:
          PackStoreView(strings: strings)
        }
      }
    }
    .environment(\.layoutDirection, direction)
    .environmentObject(deckRepo)
    .environmentObject(packStore)
    .environmentObject(billingProvider)
  }
}

#if DEBUG
struct ContentView_Previews: PreviewProvider {
  static var previews: some View {
    Group {
      ContentView(dependencies: PreviewData.makeDependencies(language: .english))
        .previewDisplayName("Fictionary • Light")

      ContentView(dependencies: PreviewData.makeDependencies(language: .english))
        .preferredColorScheme(.dark)
        .previewDisplayName("Fictionary • Dark")

      ContentView(dependencies: PreviewData.makeDependencies(language: .hebrew))
        .previewDisplayName("Fictionary • Hebrew RTL")

      ContentView(dependencies: PreviewData.makeDependencies(language: .german))
        .previewDisplayName("Fictionary • Deutsch")
    }
  }
}
#endif
