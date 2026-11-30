import SwiftUI

struct PlayerDraft: Identifiable, Equatable {
  let id: String
  var name: String
  var avatarEmoji: String
  var avatarColorIndex: Int

  init(
    id: String = UUID().uuidString.prefix(8).lowercased(),
    name: String,
    avatarEmoji: String,
    avatarColorIndex: Int
  ) {
    self.id = String(id)
    self.name = name
    self.avatarEmoji = avatarEmoji
    self.avatarColorIndex = avatarColorIndex
  }
}

@MainActor
final class SinglePhoneViewModel: ObservableObject {
  @Published var draftPlayers: [PlayerDraft] = [
    PlayerDraft(name: "Alex", avatarEmoji: PartyTheme.playerEmojis[0], avatarColorIndex: 0),
    PlayerDraft(name: "Maya", avatarEmoji: PartyTheme.playerEmojis[1], avatarColorIndex: 1),
    PlayerDraft(name: "Sam", avatarEmoji: PartyTheme.playerEmojis[2], avatarColorIndex: 2),
    PlayerDraft(name: "Jordan", avatarEmoji: PartyTheme.playerEmojis[3], avatarColorIndex: 3),
  ]
  @Published var useTargetScore = false
  @Published var rotations = 2
  @Published var targetScore = 10
  @Published var gameState: GameState?

  func addPlayer() {
    guard draftPlayers.count < GameEngine.maxPlayers else { return }
    let idx = draftPlayers.count
    draftPlayers.append(
      PlayerDraft(
        name: "Player \(idx + 1)",
        avatarEmoji: PartyTheme.playerEmojis[idx % PartyTheme.playerEmojis.count],
        avatarColorIndex: idx % 8
      )
    )
  }

  func removePlayer(id: String) {
    guard draftPlayers.count > GameEngine.minPlayers else { return }
    draftPlayers.removeAll { $0.id == id }
  }

  func cycleAvatar(id: String) {
    guard let idx = draftPlayers.firstIndex(where: { $0.id == id }) else { return }
    let cur = draftPlayers[idx]
    let nextEmojiIdx = ((PartyTheme.playerEmojis.firstIndex(of: cur.avatarEmoji) ?? 0) + 1) % PartyTheme.playerEmojis.count
    draftPlayers[idx].avatarEmoji = PartyTheme.playerEmojis[nextEmojiIdx]
    draftPlayers[idx].avatarColorIndex = (cur.avatarColorIndex + 1) % 8
  }

  @discardableResult
  func startMatch(deckRepo: DeckRepository) -> Bool {
    let players = draftPlayers.enumerated().map { idx, d in
      let clean = d.name.trimmingCharacters(in: .whitespacesAndNewlines)
      return Player(
        id: d.id,
        name: clean.isEmpty ? "Player \(idx + 1)" : clean,
        avatarColorIndex: d.avatarColorIndex,
        avatarEmoji: d.avatarEmoji
      )
    }
    guard players.count >= GameEngine.minPlayers else { return false }
    let cards = deckRepo.getWords(for: deckRepo.activeDeckIds)
    guard !cards.isEmpty else { return false }

    let wc: WinCondition = useTargetScore ? .targetScore(points: targetScore) : .fixedRounds(rotations: rotations)
    let config = GameConfig(winCondition: wc, selectedDeckIds: Array(deckRepo.activeDeckIds))
    let started = GameEngine.startMatch(
      players: players,
      deckCards: cards,
      config: config,
      mode: .singlePhone,
      recentlyUsedWordIds: deckRepo.getPlayedWordIds(),
      lastWordId: deckRepo.getLastPlayedWordId()
    )
    deckRepo.recordWordPlayed(started.currentCard.id, availablePoolIds: Set(cards.map(\.id)))
    gameState = started
    return true
  }

  func advanceFromWordIntro() {
    guard let s = gameState else { return }
    gameState = GameEngine.advanceFromWordIntro(s)
  }

  func advancePeek() {
    guard let s = gameState else { return }
    gameState = GameEngine.advanceSinglePhonePeek(s)
  }

  func submitGuess(_ explainerId: String) {
    guard let s = gameState else { return }
    gameState = GameEngine.submitGuess(s, chosenExplainerId: explainerId)
  }

  func nextRoundOrFinish(deckRepo: DeckRepository) {
    guard let s = gameState else { return }
    let next = GameEngine.nextRoundOrFinish(s)
    if next.currentCard.id != s.currentCard.id {
      deckRepo.recordWordPlayed(next.currentCard.id, availablePoolIds: Set(s.allDeckCards.map(\.id)))
    }
    gameState = next
  }

  func playAgain(deckRepo: DeckRepository) {
    guard let s = gameState else { return }
    let cards = deckRepo.getWords(for: deckRepo.activeDeckIds)
    let next = GameEngine.playAgain(
      s,
      deckCards: cards,
      recentlyUsedWordIds: deckRepo.getPlayedWordIds(),
      lastWordId: deckRepo.getLastPlayedWordId() ?? s.currentCard.id
    )
    deckRepo.recordWordPlayed(next.currentCard.id, availablePoolIds: Set(cards.map(\.id)))
    gameState = next
  }

  func endMatch() {
    gameState = nil
  }
}

struct SinglePhoneSetupView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @ObservedObject var viewModel: SinglePhoneViewModel
  let strings: AppStrings
  let onStartGame: () -> Void

  @State private var showAllLanguages = false

  private var visibleDecks: [WordDeck] {
    showAllLanguages
      ? deckRepo.allDecks
      : deckRepo.allDecks.filter { $0.languageCode == deckRepo.appLanguage.code }
  }

  private var activeWordCount: Int {
    deckRepo.allDecks.filter { deckRepo.activeDeckIds.contains($0.id) }.reduce(0) { $0 + $1.words.count }
  }

  var body: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 18) {
        HStack {
          VStack(alignment: .leading, spacing: 2) {
            Text(strings.playersHeader(viewModel.draftPlayers.count, GameEngine.maxPlayers))
              .font(.title3.weight(.bold))
            Text(strings.tapAvatarHint)
              .font(.caption)
              .foregroundStyle(.secondary)
          }
          Spacer()
          if viewModel.draftPlayers.count < GameEngine.maxPlayers {
            Button(action: viewModel.addPlayer) {
              Label(strings.addPlayer, systemImage: "plus")
                .font(.subheadline.weight(.bold))
            }
            .buttonStyle(.bordered)
          }
        }

        VStack(spacing: 10) {
          ForEach($viewModel.draftPlayers) { $player in
            HStack(spacing: 10) {
              Button {
                viewModel.cycleAvatar(id: player.id)
              } label: {
                PlayerAvatar(emoji: player.avatarEmoji, colorIndex: player.avatarColorIndex, size: 44)
              }
              .buttonStyle(.plain)
              .hoverEffect(.highlight)
              .accessibilityLabel(strings.tapAvatarHint)

              TextField(strings.playerPlaceholder(1), text: $player.name)
                .textFieldStyle(.roundedBorder)

              if viewModel.draftPlayers.count > GameEngine.minPlayers {
                Button {
                  viewModel.removePlayer(id: player.id)
                } label: {
                  Image(systemName: "xmark.circle.fill")
                    .foregroundStyle(.secondary)
                    .frame(minWidth: 44, minHeight: 44)
                }
                .buttonStyle(.plain)
                .accessibilityLabel(strings.delete)
              }
            }
            .padding(10)
            .background(RoundedRectangle(cornerRadius: 18).fill(Color(.secondarySystemGroupedBackground)))
          }
        }

        Text(strings.matchEndHeader).font(.title3.weight(.bold))

        Picker("", selection: $viewModel.useTargetScore) {
          Text(strings.fixedRounds).tag(false)
          Text(strings.targetScore).tag(true)
        }
        .pickerStyle(.segmented)

        VStack(alignment: .leading, spacing: 10) {
          if !viewModel.useTargetScore {
            Text(strings.fullRotationsInfo(viewModel.rotations * viewModel.draftPlayers.count))
              .font(.subheadline.weight(.semibold))
            HStack(spacing: 8) {
              ForEach([1, 2, 3, 4], id: \.self) { r in
                Button {
                  viewModel.rotations = r
                } label: {
                  Text("\(r)x")
                    .font(.subheadline.weight(.bold))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                }
                .buttonStyle(.borderedProminent)
                .tint(viewModel.rotations == r ? PartyTheme.electricViolet : Color(.tertiarySystemFill))
                .foregroundStyle(viewModel.rotations == r ? .white : .primary)
              }
            }
          } else {
            Text(strings.firstToPointsInfo(viewModel.targetScore))
              .font(.subheadline.weight(.semibold))
            HStack(spacing: 8) {
              ForEach([6, 10, 14, 20], id: \.self) { pts in
                Button {
                  viewModel.targetScore = pts
                } label: {
                  Text(strings.pointsShort(pts))
                    .font(.subheadline.weight(.bold))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                }
                .buttonStyle(.borderedProminent)
                .tint(viewModel.targetScore == pts ? PartyTheme.electricViolet : Color(.tertiarySystemFill))
                .foregroundStyle(viewModel.targetScore == pts ? .white : .primary)
              }
            }
          }
        }
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 18).fill(Color(.secondarySystemGroupedBackground)))

        HStack {
          Text("\(strings.wordDecksHeader) (\(deckRepo.appLanguage.flag))")
            .font(.title3.weight(.bold))
          Spacer()
          Button(showAllLanguages ? deckRepo.appLanguage.nativeName : strings.showAllLanguages) {
            showAllLanguages.toggle()
          }
          .font(.subheadline.weight(.semibold))
        }

        LazyVGrid(columns: [GridItem(.adaptive(minimum: 150), spacing: 8)], spacing: 8) {
          ForEach(visibleDecks) { deck in
            let selected = deckRepo.activeDeckIds.contains(deck.id)
            Button {
              deckRepo.toggleDeckActive(deck.id)
            } label: {
              HStack {
                Text("\(deck.emoji) \(deck.name)")
                  .font(.caption.weight(.semibold))
                  .lineLimit(1)
                Spacer()
                Text("\(deck.words.count)")
                  .font(.caption2.weight(.bold))
              }
              .padding(.horizontal, 10)
              .padding(.vertical, 10)
              .background(
                RoundedRectangle(cornerRadius: 14)
                  .fill(selected ? PartyTheme.electricVioletLight : Color(.secondarySystemGroupedBackground))
              )
              .overlay(
                RoundedRectangle(cornerRadius: 14)
                  .strokeBorder(selected ? PartyTheme.electricViolet : Color.clear, lineWidth: 1.5)
              )
            }
            .buttonStyle(.plain)
          }
        }
      }
      .padding(20)
      .ipadCenteredColumn()
    }
    .background(Color(.systemGroupedBackground))
    .navigationTitle(strings.singlePhoneSetupTitle)
    .safeAreaInset(edge: .bottom) {
      Button {
        if viewModel.startMatch(deckRepo: deckRepo) {
          onStartGame()
        }
      } label: {
        Label(strings.dealTheCards(activeWordCount), systemImage: "play.fill")
          .font(.headline)
          .frame(maxWidth: .infinity)
          .frame(height: 54)
      }
      .buttonStyle(.borderedProminent)
      .tint(PartyTheme.electricViolet)
      .clipShape(RoundedRectangle(cornerRadius: 18))
      .disabled(activeWordCount == 0)
      .padding(.horizontal, 20)
      .padding(.vertical, 12)
      .ipadCenteredColumn()
      .background(.ultraThinMaterial)
    }
  }
}

struct SinglePhoneGameView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @ObservedObject var viewModel: SinglePhoneViewModel
  let strings: AppStrings
  let onExitGame: () -> Void

  @State private var showScoreboard = false
  @State private var showExitConfirm = false
  @State private var cardFlipped = false
  @State private var selectedExplainerId: String?

  var body: some View {
    Group {
      if let state = viewModel.gameState {
        let roundLabel: String = {
          switch state.config.winCondition {
          case .fixedRounds(let r): return strings.roundOfTotal(state.roundNumber, r * state.players.count)
          case .targetScore(let pts): return strings.roundWithGoal(state.roundNumber, pts)
          }
        }()

        Group {
          switch state.phase {
          case .wordIntro:
            wordIntroView(state: state, roundLabel: roundLabel)
          case .passAndPeek:
            passAndPeekView(state: state)
          case .guessing, .announcing:
            guesserPickView(state: state)
          case .reveal:
            RevealPhaseView(
              state: state,
              strings: strings,
              canAdvance: true,
              waitingLabel: "",
              onNextRound: {
                selectedExplainerId = nil
                cardFlipped = false
                viewModel.nextRoundOrFinish(deckRepo: deckRepo)
              }
            )
          case .gameOver:
            GameOverPodiumView(
              state: state,
              strings: strings,
              canPlayAgain: true,
              exitLabel: strings.backToHome,
              onPlayAgain: {
                selectedExplainerId = nil
                cardFlipped = false
                viewModel.playAgain(deckRepo: deckRepo)
              },
              onExit: {
                viewModel.endMatch()
                onExitGame()
              }
            )
          }
        }
        .navigationTitle(roundLabel)
        .navigationBarTitleDisplayMode(.inline)
        .navigationBarBackButtonHidden(true)
        .toolbar {
          ToolbarItem(placement: .cancellationAction) {
            Button { showExitConfirm = true } label: {
              Image(systemName: "xmark")
            }
            .accessibilityLabel(strings.leave)
          }
          ToolbarItem(placement: .primaryAction) {
            Button { showScoreboard = true } label: {
              Image(systemName: "list.number")
            }
            .accessibilityLabel(strings.liveScoreboardTitle)
          }
        }
        .sheet(isPresented: $showScoreboard) {
          ScoreboardSheet(state: state, strings: strings)
        }
        .alert(strings.leaveMatchTitle, isPresented: $showExitConfirm) {
          Button(strings.keepPlaying, role: .cancel) {}
          Button(strings.leave, role: .destructive) {
            viewModel.endMatch()
            onExitGame()
          }
        } message: {
          Text(strings.leaveMatchBody)
        }
      }
    }
    .background(Color(.systemGroupedBackground))
  }

  private func wordIntroView(state: GameState, roundLabel: String) -> some View {
    ScrollView {
      VStack(spacing: 18) {
        WordHeroCard(
          card: state.currentCard,
          guesser: state.guesser,
          roundLabel: roundLabel,
          isSuddenDeath: state.isSuddenDeath,
          strings: strings
        )

        VStack(alignment: .leading, spacing: 8) {
          Text(strings.howRoundPlaysTitle).font(.headline)
          Text(strings.howRoundPlaysBody(state.assignments.count, state.guesser.name))
            .font(.subheadline)
            .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(18)
        .background(RoundedRectangle(cornerRadius: 22).fill(Color(.secondarySystemGroupedBackground)))

        Button {
          cardFlipped = false
          viewModel.advanceFromWordIntro()
        } label: {
          Label(strings.passToPlayer(state.assignments.first?.playerName ?? ""), systemImage: "play.fill")
            .font(.headline)
            .frame(maxWidth: .infinity)
            .frame(height: 56)
        }
        .buttonStyle(.borderedProminent)
        .tint(PartyTheme.electricViolet)
        .clipShape(RoundedRectangle(cornerRadius: 18))
      }
      .padding(20)
      .ipadCenteredColumn()
    }
  }

  private func passAndPeekView(state: GameState) -> some View {
    let assignment = state.assignments[min(state.currentPeekIndex, state.assignments.count - 1)]
    let accent = PartyTheme.partyColor(assignment.avatarColorIndex)
    let isLast = state.currentPeekIndex == state.assignments.count - 1
    let nextName = isLast ? state.guesser.name : state.assignments[state.currentPeekIndex + 1].playerName

    return VStack(spacing: 16) {
      HStack {
        Text(strings.explainerProgress(state.currentPeekIndex + 1, state.assignments.count))
          .font(.subheadline.weight(.bold))
          .foregroundStyle(PartyTheme.electricViolet)
        Spacer()
        Text(strings.wordColon(state.currentCard.word))
          .font(.subheadline.weight(.semibold))
          .foregroundStyle(.secondary)
      }

      ProgressView(value: Double(state.currentPeekIndex + 1), total: Double(state.assignments.count))
        .tint(accent)

      FlipCard(flipped: cardFlipped) {
        // Front: Privacy shield
        VStack(spacing: 14) {
          Label(strings.eyesOnly, systemImage: "lock.fill")
            .font(.caption.weight(.bold))
            .foregroundStyle(.white)
            .padding(.horizontal, 14)
            .padding(.vertical, 6)
            .background(Capsule().fill(Color.white.opacity(0.22)))

          Text(assignment.avatarEmoji).font(.system(size: 64))
          Text(strings.passToPlayer(assignment.playerName))
            .font(.title.weight(.black))
            .foregroundStyle(.white)
            .multilineTextAlignment(.center)
          Text(strings.noPeekingHint(state.guesser.name))
            .font(.subheadline)
            .foregroundStyle(Color.white.opacity(0.9))
            .multilineTextAlignment(.center)

          Label(strings.tapCardToFlip, systemImage: "hand.tap.fill")
            .font(.headline)
            .foregroundStyle(accent)
            .padding(.horizontal, 18)
            .padding(.vertical, 12)
            .background(RoundedRectangle(cornerRadius: 18).fill(.white))
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .padding(24)
        .background(
          RoundedRectangle(cornerRadius: 28)
            .fill(LinearGradient(colors: [accent, PartyTheme.electricViolet], startPoint: .topLeading, endPoint: .bottomTrailing))
        )
        .contentShape(RoundedRectangle(cornerRadius: 28))
        .hoverEffect(.lift)
        .onTapGesture { cardFlipped = true }
      } back: {
        // Back: Secret definition
        ScrollView {
          VStack(spacing: 14) {
            HStack(spacing: 8) {
              PlayerAvatar(emoji: assignment.avatarEmoji, colorIndex: assignment.avatarColorIndex, size: 34)
              Text(strings.playerCardTitle(assignment.playerName))
                .font(.headline)
                .foregroundStyle(accent)
            }
            Text(state.currentCard.word)
              .font(.title.weight(.black))
              .multilineTextAlignment(.center)
            if !state.currentCard.pronunciation.isEmpty {
              Text("\(state.currentCard.partOfSpeech) • \(state.currentCard.pronunciation)")
                .font(.subheadline)
                .foregroundStyle(.secondary)
            }
            RoleBadgePill(isTruth: assignment.isRealDefinition, strings: strings)
            Text("“\(assignment.definition)”")
              .font(.title3.weight(.semibold))
              .multilineTextAlignment(.center)
              .padding(18)
              .frame(maxWidth: .infinity)
              .background(RoundedRectangle(cornerRadius: 18).fill(Color(.tertiarySystemFill)))
            Text(strings.announceAloudHint)
              .font(.caption)
              .foregroundStyle(.secondary)
              .multilineTextAlignment(.center)
          }
          .padding(22)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(RoundedRectangle(cornerRadius: 28).fill(Color(.secondarySystemGroupedBackground)))
        .overlay(RoundedRectangle(cornerRadius: 28).strokeBorder(accent, lineWidth: 3))
      }

      if cardFlipped {
        Button {
          cardFlipped = false
          viewModel.advancePeek()
        } label: {
          Label(
            isLast ? strings.hideAndHandToGuesser(state.guesser.name) : strings.hideAndPassNext(nextName),
            systemImage: "eye.slash.fill"
          )
          .font(.headline)
          .frame(maxWidth: .infinity)
          .frame(height: 54)
        }
        .buttonStyle(.borderedProminent)
        .tint(accent)
        .clipShape(RoundedRectangle(cornerRadius: 18))
      } else {
        Spacer().frame(height: 54)
      }
    }
    .padding(20)
    .ipadCenteredColumn(maxWidth: 560)
  }

  private func guesserPickView(state: GameState) -> some View {
    VStack(spacing: 12) {
      ScrollView {
        VStack(spacing: 12) {
          HStack(spacing: 12) {
            Text(state.guesser.avatarEmoji).font(.largeTitle)
            VStack(alignment: .leading, spacing: 2) {
              Text(strings.guesserTurnTitle(state.guesser.name))
                .font(.headline)
                .foregroundStyle(Color(hex: 0x2B1B00))
              Text(strings.whichDefinitionReal(state.currentCard.word))
                .font(.subheadline)
                .foregroundStyle(Color(hex: 0x4A3100))
            }
            Spacer()
          }
          .padding(16)
          .background(RoundedRectangle(cornerRadius: 22).fill(PartyTheme.sunnyAmber))

          ForEach(state.assignments) { assignment in
            let isSelected = selectedExplainerId == assignment.playerId
            let accent = PartyTheme.partyColor(assignment.avatarColorIndex)
            Button {
              selectedExplainerId = assignment.playerId
            } label: {
              VStack(alignment: .leading, spacing: 10) {
                HStack {
                  PlayerAvatar(emoji: assignment.avatarEmoji, colorIndex: assignment.avatarColorIndex, size: 38)
                  Text(assignment.playerName).font(.headline).foregroundStyle(.primary)
                  Spacer()
                  if isSelected {
                    Image(systemName: "checkmark.circle.fill").foregroundStyle(accent)
                  }
                }
                Text(assignment.definition)
                  .font(.body)
                  .foregroundStyle(.primary)
                  .multilineTextAlignment(.leading)
              }
              .padding(16)
              .frame(maxWidth: .infinity, alignment: .leading)
              .background(
                RoundedRectangle(cornerRadius: 20)
                  .fill(isSelected ? accent.opacity(0.14) : Color(.secondarySystemGroupedBackground))
              )
              .overlay(
                RoundedRectangle(cornerRadius: 20)
                  .strokeBorder(isSelected ? accent : Color.gray.opacity(0.25), lineWidth: isSelected ? 3 : 1)
              )
            }
            .buttonStyle(.plain)
          }
        }
        .padding(.horizontal, 20)
        .padding(.top, 10)
        .ipadCenteredColumn()
      }

      let pickedName = state.assignments.first { $0.playerId == selectedExplainerId }?.playerName
      Button {
        if let id = selectedExplainerId {
          viewModel.submitGuess(id)
        }
      } label: {
        Text(pickedName.map(strings.lockInPick) ?? strings.tapDefinitionAbove)
          .font(.headline)
          .frame(maxWidth: .infinity)
          .frame(height: 54)
      }
      .buttonStyle(.borderedProminent)
      .tint(PartyTheme.mintEmerald)
      .clipShape(RoundedRectangle(cornerRadius: 18))
      .disabled(selectedExplainerId == nil)
      .keyboardShortcut(.defaultAction)
      .padding(.horizontal, 20)
      .padding(.bottom, 12)
      .ipadCenteredColumn()
    }
  }
}

#if DEBUG
struct SinglePhoneViews_Previews: PreviewProvider {
  static var previews: some View {
    Group {
      NavigationStack {
        SinglePhoneSetupView(
          viewModel: PreviewData.makeSinglePhoneVM(),
          strings: .english,
          onStartGame: {}
        )
      }
      .environmentObject(PreviewData.makeDeckRepo())
      .previewDisplayName("Setup")

      NavigationStack {
        SinglePhoneGameView(
          viewModel: PreviewData.makeSinglePhoneVM(phase: .wordIntro),
          strings: .english,
          onExitGame: {}
        )
      }
      .environmentObject(PreviewData.makeDeckRepo())
      .previewDisplayName("Word Intro")

      NavigationStack {
        SinglePhoneGameView(
          viewModel: PreviewData.makeSinglePhoneVM(phase: .passAndPeek),
          strings: .english,
          onExitGame: {}
        )
      }
      .environmentObject(PreviewData.makeDeckRepo())
      .previewDisplayName("Pass & Peek Card")

      NavigationStack {
        SinglePhoneGameView(
          viewModel: PreviewData.makeSinglePhoneVM(phase: .guessing),
          strings: .english,
          onExitGame: {}
        )
      }
      .environmentObject(PreviewData.makeDeckRepo())
      .previewDisplayName("Guesser Pick")

      NavigationStack {
        SinglePhoneGameView(
          viewModel: PreviewData.makeSinglePhoneVM(phase: .reveal, guesserCorrect: true),
          strings: .english,
          onExitGame: {}
        )
      }
      .environmentObject(PreviewData.makeDeckRepo())
      .preferredColorScheme(.dark)
      .previewDisplayName("Reveal • Dark")
    }
  }
}
#endif
