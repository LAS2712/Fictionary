import SwiftUI

struct HomeView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @Environment(\.horizontalSizeClass) private var horizontalSizeClass
  let strings: AppStrings
  let onSinglePhone: () -> Void
  let onMultiPhone: () -> Void
  let onDecks: () -> Void
  let onPackStore: () -> Void

  @State private var showRules = false
  @State private var showLanguageSheet = false
  @State private var showPrivacySheet = false

  private var activeDecksCount: Int {
    deckRepo.allDecks.filter { deckRepo.activeDeckIds.contains($0.id) }.count
  }

  private var activeWordCount: Int {
    deckRepo.allDecks
      .filter { deckRepo.activeDeckIds.contains($0.id) }
      .reduce(0) { $0 + $1.words.count }
  }

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 16) {
        // Language & Privacy bar
        HStack {
          Button {
            showPrivacySheet = true
          } label: {
            Image(systemName: "info.circle")
              .font(.title3)
              .foregroundStyle(PartyTheme.electricViolet)
              .frame(width: 38, height: 38)
              .background(Circle().fill(Color(.secondarySystemGroupedBackground)))
              .overlay(Circle().strokeBorder(PartyTheme.electricViolet.opacity(0.3), lineWidth: 1.5))
          }
          .buttonStyle(.plain)
          .hoverEffect(.highlight)
          .accessibilityLabel("About & Privacy")

          Spacer()
          Button {
            showLanguageSheet = true
          } label: {
            HStack(spacing: 6) {
              Image(systemName: "globe")
                .foregroundStyle(PartyTheme.electricViolet)
              Text("\(deckRepo.appLanguage.flag) \(deckRepo.appLanguage.nativeName)")
                .font(.subheadline.weight(.bold))
                .foregroundStyle(.primary)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 8)
            .background(Capsule().fill(Color(.secondarySystemGroupedBackground)))
            .overlay(Capsule().strokeBorder(PartyTheme.electricViolet.opacity(0.35), lineWidth: 1.5))
          }
          .hoverEffect(.highlight)
          .keyboardShortcut("l", modifiers: .command)
          .accessibilityLabel(strings.languageDialogTitle)
        }

        // Hero Banner
        HStack(spacing: 12) {
          VStack(alignment: .leading, spacing: 8) {
            Text(strings.heroBadge)
              .font(.caption2.weight(.black))
              .foregroundStyle(Color(hex: 0x2B1B00))
              .padding(.horizontal, 10)
              .padding(.vertical, 4)
              .background(Capsule().fill(PartyTheme.sunnyAmber))

            Text(strings.appTitle)
              .font(.system(size: 38, weight: .black, design: .rounded))
              .foregroundStyle(.white)

            Text(strings.heroTagline)
              .font(.subheadline)
              .foregroundStyle(Color.white.opacity(0.9))

            Text(strings.decksAndWordsReady(activeDecksCount, activeWordCount))
              .font(.caption.weight(.bold))
              .foregroundStyle(PartyTheme.sunnyAmber)
          }

          Spacer(minLength: 0)

          // Playful mini card fan
          ZStack {
            miniCard("?", color: PartyTheme.coralPunch)
              .offset(x: -14, y: 4)
              .rotationEffect(.degrees(-14))
            miniCard("!", color: PartyTheme.mintEmerald)
              .offset(x: 14, y: 4)
              .rotationEffect(.degrees(14))
            miniCard("🎭", color: PartyTheme.sunnyAmber)
              .offset(y: -4)
          }
          .frame(width: 88, height: 88)
        }
        .padding(22)
        .background(
          RoundedRectangle(cornerRadius: 30)
            .fill(
              LinearGradient(
                colors: [PartyTheme.electricViolet, PartyTheme.electricVioletDark, Color(hex: 0x9C27B0)],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
              )
            )
        )
        .shadow(color: PartyTheme.electricViolet.opacity(0.3), radius: 12, y: 6)

        Text(strings.chooseGameMode)
          .font(.title3.weight(.bold))

        if horizontalSizeClass == .regular {
          HStack(alignment: .top, spacing: 14) {
            modeCard(
              title: strings.singlePhoneTitle,
              subtitle: strings.singlePhoneSubtitle,
              badge: strings.singlePhoneBadge,
              systemImage: "iphone",
              colors: [PartyTheme.coralPunch, Color(hex: 0xFF7A3D)],
              action: onSinglePhone
            )
            .keyboardShortcut("1", modifiers: .command)

            modeCard(
              title: strings.multiPhoneTitle,
              subtitle: strings.multiPhoneSubtitle,
              badge: strings.multiPhoneBadge,
              systemImage: "wifi",
              colors: [PartyTheme.electricViolet, PartyTheme.skyCyan],
              action: onMultiPhone
            )
            .keyboardShortcut("2", modifiers: .command)
          }
        } else {
          modeCard(
            title: strings.singlePhoneTitle,
            subtitle: strings.singlePhoneSubtitle,
            badge: strings.singlePhoneBadge,
            systemImage: "iphone",
            colors: [PartyTheme.coralPunch, Color(hex: 0xFF7A3D)],
            action: onSinglePhone
          )
          .keyboardShortcut("1", modifiers: .command)

          modeCard(
            title: strings.multiPhoneTitle,
            subtitle: strings.multiPhoneSubtitle,
            badge: strings.multiPhoneBadge,
            systemImage: "wifi",
            colors: [PartyTheme.electricViolet, PartyTheme.skyCyan],
            action: onMultiPhone
          )
          .keyboardShortcut("2", modifiers: .command)
        }

        HStack(spacing: 12) {
          utilityTile(
            title: strings.wordDecksTitle,
            subtitle: strings.wordDecksSubtitle(activeWordCount),
            systemImage: "square.stack.3d.up.fill",
            accent: PartyTheme.mintEmerald,
            action: onDecks
          )
          .keyboardShortcut("d", modifiers: .command)

          utilityTile(
            title: strings.packStoreTitle,
            subtitle: strings.packStoreSubtitle,
            systemImage: "arrow.down.circle.fill",
            accent: PartyTheme.electricViolet,
            action: onPackStore
          )
          .keyboardShortcut("p", modifiers: .command)
        }

        Button(action: { showRules = true }) {
          HStack(spacing: 14) {
            Image(systemName: "questionmark.circle.fill")
              .font(.title2)
              .foregroundStyle(PartyTheme.sunnyAmber)
              .frame(width: 42, height: 42)
              .background(RoundedRectangle(cornerRadius: 13).fill(PartyTheme.sunnyAmber.opacity(0.2)))
            VStack(alignment: .leading, spacing: 2) {
              Text(strings.howToPlayTitle)
                .font(.headline)
                .foregroundStyle(.primary)
              Text(strings.howToPlaySubtitle)
                .font(.caption)
                .foregroundStyle(.secondary)
            }
            Spacer()
            Image(systemName: "chevron.forward")
              .foregroundStyle(.secondary)
          }
          .padding(14)
          .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))
          .overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(PartyTheme.sunnyAmber.opacity(0.5), lineWidth: 1.5))
        }
        .buttonStyle(.plain)
      }
      .padding(20)
      .ipadCenteredColumn()
    }
    .background(Color(.systemGroupedBackground))
    .sheet(isPresented: $showRules) {
      HowToPlaySheet(strings: strings)
    }
    .sheet(isPresented: $showLanguageSheet) {
      languagePickerSheet
    }
    .sheet(isPresented: $showPrivacySheet) {
      AboutAndPrivacySheet(strings: strings)
    }
  }

  private var languagePickerSheet: some View {
    NavigationStack {
      List {
        Section(footer: Text(strings.languageDialogSubtitle)) {
          ForEach(AppLanguage.allCases) { lang in
            Button {
              deckRepo.setAppLanguage(lang)
              showLanguageSheet = false
            } label: {
              HStack {
                Text(lang.flag).font(.title2)
                VStack(alignment: .leading) {
                  Text(lang.nativeName).font(.headline).foregroundStyle(.primary)
                  if lang.isRtl {
                    Text("RTL • מימין לשמאל").font(.caption).foregroundStyle(.secondary)
                  }
                }
                Spacer()
                if deckRepo.appLanguage == lang {
                  Image(systemName: "checkmark.circle.fill")
                    .foregroundStyle(PartyTheme.electricViolet)
                }
              }
            }
          }
        }
      }
      .navigationTitle(strings.languageDialogTitle)
      .toolbar {
        ToolbarItem(placement: .cancellationAction) {
          Button(strings.close) { showLanguageSheet = false }
        }
      }
    }
    .presentationDetents([.medium])
  }

  private func miniCard(_ symbol: String, color: Color) -> some View {
    Text(symbol)
      .font(.title2.weight(.black))
      .foregroundStyle(.white)
      .frame(width: 44, height: 60)
      .background(RoundedRectangle(cornerRadius: 12).fill(color))
      .overlay(RoundedRectangle(cornerRadius: 12).strokeBorder(.white, lineWidth: 2))
      .shadow(radius: 3)
  }

  private func modeCard(
    title: String,
    subtitle: String,
    badge: String,
    systemImage: String,
    colors: [Color],
    action: @escaping () -> Void
  ) -> some View {
    Button(action: action) {
      HStack(spacing: 14) {
        Image(systemName: systemImage)
          .font(.title)
          .foregroundStyle(.white)
          .frame(width: 56, height: 56)
          .background(RoundedRectangle(cornerRadius: 16).fill(Color.white.opacity(0.22)))
        VStack(alignment: .leading, spacing: 4) {
          Text(badge)
            .font(.caption2.weight(.bold))
            .foregroundStyle(.white)
            .padding(.horizontal, 9)
            .padding(.vertical, 3)
            .background(Capsule().fill(Color.white.opacity(0.24)))
          Text(title)
            .font(.title3.weight(.bold))
            .foregroundStyle(.white)
          Text(subtitle)
            .font(.caption)
            .foregroundStyle(Color.white.opacity(0.92))
            .multilineTextAlignment(.leading)
        }
        Spacer()
        Image(systemName: "arrow.right")
          .font(.headline)
          .foregroundStyle(.white)
          .frame(width: 34, height: 34)
          .background(Circle().fill(Color.white.opacity(0.24)))
      }
      .padding(18)
      .background(
        RoundedRectangle(cornerRadius: 24)
          .fill(LinearGradient(colors: colors, startPoint: .topLeading, endPoint: .bottomTrailing))
      )
      .shadow(color: colors.first?.opacity(0.28) ?? .clear, radius: 8, y: 4)
      .contentShape(RoundedRectangle(cornerRadius: 24))
      .hoverEffect(.lift)
    }
    .buttonStyle(.plain)
  }

  private func utilityTile(
    title: String,
    subtitle: String,
    systemImage: String,
    accent: Color,
    action: @escaping () -> Void
  ) -> some View {
    Button(action: action) {
      VStack(alignment: .leading, spacing: 8) {
        Image(systemName: systemImage)
          .font(.title3)
          .foregroundStyle(accent)
          .frame(width: 40, height: 40)
          .background(RoundedRectangle(cornerRadius: 12).fill(accent.opacity(0.18)))
        Text(title)
          .font(.headline)
          .foregroundStyle(.primary)
        Text(subtitle)
          .font(.caption)
          .foregroundStyle(.secondary)
          .multilineTextAlignment(.leading)
      }
      .frame(maxWidth: .infinity, minHeight: 118, alignment: .topLeading)
      .padding(14)
      .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))
      .overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(accent.opacity(0.35), lineWidth: 1.5))
      .contentShape(RoundedRectangle(cornerRadius: 20))
      .hoverEffect(.highlight)
    }
    .buttonStyle(.plain)
  }
}

#if DEBUG
struct HomeView_Previews: PreviewProvider {
  static var previews: some View {
    Group {
      NavigationStack {
        HomeView(strings: .english, onSinglePhone: {}, onMultiPhone: {}, onDecks: {}, onPackStore: {})
      }
      .environmentObject(PreviewData.makeDeckRepo(language: .english))
      .previewDisplayName("English • Light")

      NavigationStack {
        HomeView(strings: .english, onSinglePhone: {}, onMultiPhone: {}, onDecks: {}, onPackStore: {})
      }
      .environmentObject(PreviewData.makeDeckRepo(language: .english))
      .preferredColorScheme(.dark)
      .previewDisplayName("English • Dark")

      NavigationStack {
        HomeView(strings: .hebrew, onSinglePhone: {}, onMultiPhone: {}, onDecks: {}, onPackStore: {})
      }
      .environment(\.layoutDirection, .rightToLeft)
      .environmentObject(PreviewData.makeDeckRepo(language: .hebrew))
      .previewDisplayName("Hebrew • RTL")

      NavigationStack {
        HomeView(strings: .german, onSinglePhone: {}, onMultiPhone: {}, onDecks: {}, onPackStore: {})
      }
      .environmentObject(PreviewData.makeDeckRepo(language: .german))
      .dynamicTypeSize(.accessibility3)
      .previewDisplayName("Deutsch • Large Text")
    }
  }
}
#endif
