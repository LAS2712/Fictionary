import SwiftUI
import Combine

enum MultiPhoneRole {
  case none
  case host
  case client
}

@MainActor
final class MultiPhoneViewModel: ObservableObject {
  @Published var role: MultiPhoneRole = .none
  @Published var playerName: String = "Player"
  @Published var avatarEmoji: String = PartyTheme.playerEmojis[0]
  @Published var avatarColorIndex: Int = 0
  @Published var directAddressInput: String = ""
  @Published var useTargetScore: Bool = false
  @Published var rotations: Int = 2
  @Published var targetScore: Int = 10
  @Published var errorBanner: String?

  let hostServer = LanHostServer()
  let clientManager = LanClientManager()
  private var cancellables: Set<AnyCancellable> = []

  init() {
    hostServer.objectWillChange
      .sink { [weak self] _ in self?.objectWillChange.send() }
      .store(in: &cancellables)
    clientManager.objectWillChange
      .sink { [weak self] _ in self?.objectWillChange.send() }
      .store(in: &cancellables)
  }

  var roomSnapshot: RoomSnapshot? {
    switch role {
    case .host: return hostServer.hostSnapshot
    case .client: return clientManager.roomSnapshot
    case .none: return nil
    }
  }

  var localPlayerId: String {
    switch role {
    case .host: return hostServer.localPlayerId
    case .client:
      if case .connected(let pid) = clientManager.connectionState { return pid }
      return ""
    case .none: return ""
    }
  }

  func cycleAvatar() {
    let idx = ((PartyTheme.playerEmojis.firstIndex(of: avatarEmoji) ?? 0) + 1) % PartyTheme.playerEmojis.count
    avatarEmoji = PartyTheme.playerEmojis[idx]
    avatarColorIndex = (avatarColorIndex + 1) % 8
  }

  func openHostRoom(deckRepo: DeckRepository) {
    errorBanner = nil
    clientManager.stopDiscovery()
    clientManager.disconnect()
    let wc: WinCondition = useTargetScore ? .targetScore(points: targetScore) : .fixedRounds(rotations: rotations)
    let config = GameConfig(winCondition: wc, selectedDeckIds: Array(deckRepo.activeDeckIds))
    let activeDecks = deckRepo.allDecks.filter { deckRepo.activeDeckIds.contains($0.id) }
    let summary = "\(activeDecks.count) decks • \(activeDecks.reduce(0) { $0 + $1.words.count }) words"
    let result = hostServer.start(
      hostName: playerName,
      hostEmoji: avatarEmoji,
      hostColorIndex: avatarColorIndex,
      initialConfig: config,
      deckSummary: summary
    )
    switch result {
    case .success:
      role = .host
    case .failure(let err):
      errorBanner = err.localizedDescription
    }
  }

  func joinDiscoveredRoom(_ room: DiscoveredRoom) {
    errorBanner = nil
    hostServer.stop()
    clientManager.stopDiscovery()
    role = .client
    clientManager.connect(
      toDiscovered: room,
      playerName: playerName,
      avatarEmoji: avatarEmoji,
      avatarColorIndex: avatarColorIndex
    )
  }

  func joinDirectAddress() {
    guard let (host, port) = FictionaryNetwork.parseDirectAddress(directAddressInput) else {
      errorBanner = "Enter a valid address like 192.168.1.42:45721"
      return
    }
    errorBanner = nil
    hostServer.stop()
    clientManager.stopDiscovery()
    role = .client
    clientManager.connectDirect(
      host: host,
      port: port,
      playerName: playerName,
      avatarEmoji: avatarEmoji,
      avatarColorIndex: avatarColorIndex
    )
  }

  func hostStartGame(deckRepo: DeckRepository) {
    guard role == .host else { return }
    let cards = deckRepo.getWords(for: deckRepo.activeDeckIds)
    let poolIds = Set(cards.map(\.id))
    errorBanner = hostServer.startGame(
      deckCards: cards,
      recentlyUsedWordIds: deckRepo.getPlayedWordIds(),
      lastWordId: deckRepo.getLastPlayedWordId(),
      onWordDealt: { id in deckRepo.recordWordPlayed(id, availablePoolIds: poolIds) }
    )
  }

  func hostAdvanceWordIntro() {
    if role == .host { hostServer.advanceFromWordIntro() }
  }

  func markSelfAnnounced() {
    switch role {
    case .host: hostServer.markPlayerReady(hostServer.localPlayerId)
    case .client: clientManager.sendMarkReady()
    case .none: break
    }
  }

  func submitGuess(_ explainerId: String) {
    switch role {
    case .host: hostServer.submitGuess(guesserId: hostServer.localPlayerId, chosenExplainerId: explainerId)
    case .client: clientManager.sendGuess(chosenExplainerId: explainerId)
    case .none: break
    }
  }

  func hostNextRound(deckRepo: DeckRepository) {
    guard role == .host else { return }
    let cards = deckRepo.getWords(for: deckRepo.activeDeckIds)
    let poolIds = Set(cards.map(\.id))
    hostServer.nextRoundOrFinish { id in deckRepo.recordWordPlayed(id, availablePoolIds: poolIds) }
  }

  func hostPlayAgain(deckRepo: DeckRepository) {
    guard role == .host else { return }
    let cards = deckRepo.getWords(for: deckRepo.activeDeckIds)
    let poolIds = Set(cards.map(\.id))
    hostServer.playAgain(
      deckCards: cards,
      recentlyUsedWordIds: deckRepo.getPlayedWordIds(),
      lastWordId: deckRepo.getLastPlayedWordId(),
      onWordDealt: { id in deckRepo.recordWordPlayed(id, availablePoolIds: poolIds) }
    )
  }

  func leaveRoom() {
    hostServer.stop()
    clientManager.disconnect()
    role = .none
    errorBanner = nil
  }
}

struct MultiPhoneView: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @ObservedObject var viewModel: MultiPhoneViewModel
  let strings: AppStrings

  @State private var hubTab = 0
  @State private var showScoreboard = false
  @State private var showLeaveConfirm = false
  @State private var explainerFlipped = true
  @State private var selectedExplainerId: String?

  var body: some View {
    Group {
      if viewModel.role == .none {
        hubContent
      } else if viewModel.role == .client && viewModel.roomSnapshot == nil {
        connectingContent
      } else if let snapshot = viewModel.roomSnapshot, snapshot.gameState == nil {
        lobbyContent(snapshot: snapshot)
      } else if let state = viewModel.roomSnapshot?.gameState {
        liveGameContent(state: state)
      }
    }
    .background(Color(.systemGroupedBackground))
    .navigationTitle(navTitle)
    .navigationBarTitleDisplayMode(.inline)
    .navigationBarBackButtonHidden(viewModel.role != .none)
    .toolbar {
      if viewModel.role != .none {
        ToolbarItem(placement: .cancellationAction) {
          Button { showLeaveConfirm = true } label: {
            Image(systemName: "xmark")
          }
          .accessibilityLabel(strings.leaveRoom)
        }
      }
      if viewModel.roomSnapshot?.gameState != nil {
        ToolbarItem(placement: .primaryAction) {
          Button { showScoreboard = true } label: {
            Image(systemName: "list.number")
          }
          .accessibilityLabel(strings.liveScoreboardTitle)
        }
      }
    }
    .sheet(isPresented: $showScoreboard) {
      if let state = viewModel.roomSnapshot?.gameState {
        ScoreboardSheet(state: state, strings: strings)
      }
    }
    .alert(
      viewModel.role == .host ? strings.closeRoomConfirmTitle : strings.leaveRoomConfirmTitle,
      isPresented: $showLeaveConfirm
    ) {
      Button(strings.stay, role: .cancel) {}
      Button(viewModel.role == .host ? strings.closeRoom : strings.leave, role: .destructive) {
        viewModel.leaveRoom()
      }
    } message: {
      Text(viewModel.role == .host ? strings.closeRoomConfirmBody : strings.leaveRoomConfirmBody)
    }
    .onDisappear {
      viewModel.clientManager.stopDiscovery()
    }
  }

  private var navTitle: String {
    if let snap = viewModel.roomSnapshot, let gs = snap.gameState {
      return "\(snap.roomCode) • \(strings.roundOfTotal(gs.roundNumber, gs.totalPlannedRounds ?? gs.roundNumber))"
    }
    switch viewModel.role {
    case .host: return strings.hostLobbyTitle
    case .client: return strings.joinedRoomTitle
    case .none: return strings.multiPhoneHeader
    }
  }

  private var hubContent: some View {
    ScrollView {
      VStack(alignment: .leading, spacing: 16) {
        HStack(spacing: 12) {
          Button(action: viewModel.cycleAvatar) {
            PlayerAvatar(emoji: viewModel.avatarEmoji, colorIndex: viewModel.avatarColorIndex, size: 50)
          }
          .buttonStyle(.plain)
          TextField(strings.yourNameLabel, text: $viewModel.playerName)
            .textFieldStyle(.roundedBorder)
        }
        .padding(14)
        .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))

        if let err = viewModel.errorBanner {
          Text(err)
            .font(.subheadline)
            .foregroundStyle(.red)
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 14).fill(Color.red.opacity(0.12)))
        }

        Picker("", selection: $hubTab) {
          Text(strings.hostARoom).tag(0)
          Text(strings.joinARoom).tag(1)
        }
        .pickerStyle(.segmented)
        .onChange(of: hubTab) { newValue in
          if newValue == 1 {
            viewModel.clientManager.startDiscovery()
          } else {
            viewModel.clientManager.stopDiscovery()
          }
        }

        if hubTab == 0 {
          VStack(alignment: .leading, spacing: 12) {
            Label(strings.localWifiHostTitle, systemImage: "wifi")
              .font(.headline)
              .foregroundStyle(PartyTheme.electricViolet)
            Text(strings.localWifiHostHint)
              .font(.caption)
              .foregroundStyle(.secondary)

            Picker("", selection: $viewModel.useTargetScore) {
              Text(strings.fixedRounds).tag(false)
              Text(strings.targetScore).tag(true)
            }
            .pickerStyle(.segmented)

            if !viewModel.useTargetScore {
              Stepper("\(strings.fixedRounds): \(viewModel.rotations)x", value: $viewModel.rotations, in: 1...5)
            } else {
              Stepper("\(strings.targetScore): \(strings.pointsShort(viewModel.targetScore))", value: $viewModel.targetScore, in: 6...24, step: 2)
            }
          }
          .padding(16)
          .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))

          Button {
            viewModel.openHostRoom(deckRepo: deckRepo)
          } label: {
            Label(strings.openRoomOnWifi, systemImage: "dot.radiowaves.left.and.right")
              .font(.headline)
              .frame(maxWidth: .infinity)
              .frame(height: 54)
          }
          .buttonStyle(.borderedProminent)
          .tint(PartyTheme.electricViolet)
          .clipShape(RoundedRectangle(cornerRadius: 18))
        } else {
          HStack {
            Label(strings.nearbyRooms, systemImage: "wifi")
              .font(.headline)
              .foregroundStyle(PartyTheme.skyCyan)
            Spacer()
            Button(strings.scan) { viewModel.clientManager.startDiscovery() }
              .font(.subheadline.weight(.bold))
          }

          if viewModel.clientManager.discoveredRooms.isEmpty {
            VStack(spacing: 8) {
              if viewModel.clientManager.isDiscovering { ProgressView() }
              Text(viewModel.clientManager.isDiscovering ? strings.searchingWifi : strings.noRoomsFound)
                .font(.subheadline.weight(.semibold))
              Text(strings.noRoomsHint)
                .font(.caption)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
            .padding(20)
            .background(RoundedRectangle(cornerRadius: 18).fill(Color(.secondarySystemGroupedBackground)))
          } else {
            ForEach(viewModel.clientManager.discoveredRooms) { room in
              HStack {
                VStack(alignment: .leading) {
                  Text(room.hostName).font(.headline)
                  Text(room.endpointDescription).font(.caption).foregroundStyle(.secondary)
                }
                Spacer()
                Button(strings.join) { viewModel.joinDiscoveredRoom(room) }
                  .buttonStyle(.borderedProminent)
                  .tint(PartyTheme.electricViolet)
              }
              .padding(14)
              .background(RoundedRectangle(cornerRadius: 18).fill(Color(.secondarySystemGroupedBackground)))
            }
          }

          VStack(alignment: .leading, spacing: 10) {
            Text(strings.directConnectTitle).font(.headline)
            Text(strings.directConnectHint).font(.caption).foregroundStyle(.secondary)
            TextField("192.168.1.42:45721", text: $viewModel.directAddressInput)
              .textFieldStyle(.roundedBorder)
              .keyboardType(.numbersAndPunctuation)
            Button {
              viewModel.joinDirectAddress()
            } label: {
              Text(strings.connectToHost)
                .font(.headline)
                .frame(maxWidth: .infinity)
                .frame(height: 48)
            }
            .buttonStyle(.borderedProminent)
            .tint(PartyTheme.electricViolet)
            .disabled(viewModel.directAddressInput.trimmingCharacters(in: .whitespaces).isEmpty)
          }
          .padding(16)
          .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))
        }
      }
      .padding(20)
      .ipadCenteredColumn()
    }
  }

  private var connectingContent: some View {
    VStack(spacing: 16) {
      if case .error(let msg) = viewModel.clientManager.connectionState {
        Text("⚠️").font(.system(size: 46))
        Text(strings.connectionInterrupted).font(.title3.weight(.bold))
        Text(msg).font(.subheadline).foregroundStyle(.secondary).multilineTextAlignment(.center)
        Button(strings.backToMultiPhone) { viewModel.leaveRoom() }
          .buttonStyle(.borderedProminent)
      } else {
        ProgressView()
        Text(strings.joiningRoom).font(.headline)
        Button(strings.cancel) { viewModel.leaveRoom() }.buttonStyle(.bordered)
      }
    }
    .padding(28)
    .frame(maxWidth: .infinity, maxHeight: .infinity)
  }

  private func lobbyContent(snapshot: RoomSnapshot) -> some View {
    let isHost = viewModel.role == .host
    let needed = max(0, GameEngine.minPlayers - snapshot.lobbyPlayers.count)

    return ScrollView {
      VStack(alignment: .leading, spacing: 16) {
        VStack(spacing: 6) {
          Text(strings.roomCodeLabel).font(.caption.weight(.bold)).foregroundStyle(PartyTheme.sunnyAmber)
          Text(snapshot.roomCode).font(.system(size: 42, weight: .black, design: .rounded)).foregroundStyle(.white)
          Text(strings.wifiAddressLabel(snapshot.hostAddress, snapshot.hostPort))
            .font(.subheadline.weight(.bold))
            .foregroundStyle(.white)
            .padding(.horizontal, 14)
            .padding(.vertical, 6)
            .background(Capsule().fill(Color.white.opacity(0.2)))
          if isHost {
            Text(strings.autoDiscoverableHint)
              .font(.caption)
              .foregroundStyle(Color.white.opacity(0.9))
          }
        }
        .frame(maxWidth: .infinity)
        .padding(22)
        .background(
          RoundedRectangle(cornerRadius: 28)
            .fill(LinearGradient(colors: [PartyTheme.electricViolet, PartyTheme.skyCyan], startPoint: .topLeading, endPoint: .bottomTrailing))
        )

        Text(strings.playersInRoom(snapshot.lobbyPlayers.count, GameEngine.maxPlayers))
          .font(.title3.weight(.bold))

        ForEach(snapshot.lobbyPlayers) { player in
          HStack {
            PlayerAvatar(emoji: player.avatarEmoji, colorIndex: player.avatarColorIndex, size: 40)
            VStack(alignment: .leading) {
              Text(player.name + (player.id == viewModel.localPlayerId ? strings.youSuffix : ""))
                .font(.headline)
              if player.isHost {
                Text(strings.hostBadge).font(.caption2.weight(.bold)).foregroundStyle(PartyTheme.electricViolet)
              }
            }
            Spacer()
            if isHost && !player.isHost {
              Button { viewModel.hostServer.kickPlayer(player.id) } label: {
                Image(systemName: "xmark.circle.fill").foregroundStyle(.secondary)
              }
              .buttonStyle(.plain)
            }
          }
          .padding(12)
          .background(RoundedRectangle(cornerRadius: 16).fill(Color(.secondarySystemGroupedBackground)))
        }

        if isHost {
          Button {
            viewModel.hostStartGame(deckRepo: deckRepo)
          } label: {
            Label(needed > 0 ? strings.waitingMorePlayers(needed) : strings.startGame, systemImage: "play.fill")
              .font(.headline)
              .frame(maxWidth: .infinity)
              .frame(height: 54)
          }
          .buttonStyle(.borderedProminent)
          .tint(PartyTheme.electricViolet)
          .clipShape(RoundedRectangle(cornerRadius: 18))
          .disabled(needed > 0)
        } else {
          Text(strings.waitingHostStart)
            .font(.subheadline)
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity)
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 16).fill(Color(.tertiarySystemFill)))
        }
      }
      .padding(20)
      .ipadCenteredColumn()
    }
  }

  @ViewBuilder
  private func liveGameContent(state: GameState) -> some View {
    let isHost = viewModel.role == .host
    let roundLabel: String = {
      switch state.config.winCondition {
      case .fixedRounds(let r): return strings.roundOfTotal(state.roundNumber, r * state.players.count)
      case .targetScore(let pts): return strings.roundWithGoal(state.roundNumber, pts)
      }
    }()

    switch state.phase {
    case .wordIntro:
      let isGuesser = viewModel.localPlayerId == state.guesserId
      ScrollView {
        VStack(spacing: 18) {
          WordHeroCard(card: state.currentCard, guesser: state.guesser, roundLabel: roundLabel, isSuddenDeath: state.isSuddenDeath, strings: strings)
          VStack(spacing: 8) {
            Text(isGuesser ? strings.youAreGuesser : strings.youAreExplainer).font(.headline)
            Text(isGuesser ? strings.guesserWaitHint : strings.explainerWaitHint)
              .font(.subheadline)
              .multilineTextAlignment(.center)
          }
          .frame(maxWidth: .infinity)
          .padding(18)
          .background(RoundedRectangle(cornerRadius: 20).fill(isGuesser ? PartyTheme.sunnyAmber : Color(.secondarySystemGroupedBackground)))

          if isHost {
            Button {
              explainerFlipped = true
              selectedExplainerId = nil
              viewModel.hostAdvanceWordIntro()
            } label: {
              Label(strings.dealCardsEveryone, systemImage: "play.fill")
                .font(.headline)
                .frame(maxWidth: .infinity)
                .frame(height: 54)
            }
            .buttonStyle(.borderedProminent)
            .tint(PartyTheme.electricViolet)
            .clipShape(RoundedRectangle(cornerRadius: 18))
          } else {
            Text(strings.waitingHostDeal)
              .font(.subheadline)
              .foregroundStyle(.secondary)
              .frame(maxWidth: .infinity)
              .padding(14)
              .background(RoundedRectangle(cornerRadius: 16).fill(Color(.tertiarySystemFill)))
          }
        }
        .padding(20)
        .ipadCenteredColumn()
      }

    case .announcing, .passAndPeek, .guessing:
      if viewModel.localPlayerId == state.guesserId {
        multiGuesserView(state: state)
      } else {
        multiExplainerView(state: state)
      }

    case .reveal:
      RevealPhaseView(
        state: state,
        strings: strings,
        canAdvance: isHost,
        waitingLabel: strings.waitingHostNextRound,
        onNextRound: {
          selectedExplainerId = nil
          explainerFlipped = true
          viewModel.hostNextRound(deckRepo: deckRepo)
        }
      )

    case .gameOver:
      GameOverPodiumView(
        state: state,
        strings: strings,
        canPlayAgain: isHost,
        exitLabel: isHost ? strings.backToLobby : strings.leaveRoom,
        onPlayAgain: {
          selectedExplainerId = nil
          viewModel.hostPlayAgain(deckRepo: deckRepo)
        },
        onExit: {
          if isHost { viewModel.hostServer.returnToLobby() } else { viewModel.leaveRoom() }
        }
      )
    }
  }

  @ViewBuilder
  private func multiExplainerView(state: GameState) -> some View {
    if let myCard = state.assignments.first(where: { $0.playerId == viewModel.localPlayerId }) {
      let accent = PartyTheme.partyColor(myCard.avatarColorIndex)
      VStack(spacing: 14) {
        HStack {
          Text(strings.yourSecretCard).font(.headline)
          Spacer()
          Button(explainerFlipped ? strings.hideCard : strings.showCard) { explainerFlipped.toggle() }
        }

        FlipCard(flipped: explainerFlipped) {
          VStack(spacing: 12) {
            Image(systemName: "lock.fill").font(.largeTitle).foregroundStyle(.white)
            Text(strings.cardHidden).font(.title2.weight(.bold)).foregroundStyle(.white)
            Text(strings.tapToFlipBack).font(.subheadline).foregroundStyle(.white)
          }
          .frame(maxWidth: .infinity, maxHeight: .infinity)
          .background(RoundedRectangle(cornerRadius: 28).fill(LinearGradient(colors: [accent, PartyTheme.electricViolet], startPoint: .topLeading, endPoint: .bottomTrailing)))
          .contentShape(RoundedRectangle(cornerRadius: 28))
          .hoverEffect(.lift)
          .onTapGesture { explainerFlipped = true }
        } back: {
          ScrollView {
            VStack(spacing: 14) {
              Text(state.currentCard.word).font(.title.weight(.black))
              RoleBadgePill(isTruth: myCard.isRealDefinition, strings: strings)
              Text("“\(myCard.definition)”")
                .font(.title3.weight(.semibold))
                .multilineTextAlignment(.center)
                .padding(18)
                .frame(maxWidth: .infinity)
                .background(RoundedRectangle(cornerRadius: 18).fill(Color(.tertiarySystemFill)))
              Text(strings.announceToGuesserHint(state.guesser.name))
                .font(.caption)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            }
            .padding(22)
          }
          .frame(maxWidth: .infinity, maxHeight: .infinity)
          .background(RoundedRectangle(cornerRadius: 28).fill(Color(.secondarySystemGroupedBackground)))
          .overlay(RoundedRectangle(cornerRadius: 28).strokeBorder(accent, lineWidth: 3))
          .contentShape(RoundedRectangle(cornerRadius: 28))
          .hoverEffect(.highlight)
          .onTapGesture { explainerFlipped = false }
        }

        if !myCard.hasViewed {
          Button {
            viewModel.markSelfAnnounced()
          } label: {
            Label(strings.announcedButton, systemImage: "checkmark.circle.fill")
              .font(.headline)
              .frame(maxWidth: .infinity)
              .frame(height: 54)
          }
          .buttonStyle(.borderedProminent)
          .tint(accent)
          .clipShape(RoundedRectangle(cornerRadius: 18))
        } else {
          Text(strings.announcedDoneBanner(state.guesser.name))
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(PartyTheme.mintEmeraldDark)
            .frame(maxWidth: .infinity)
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 16).fill(PartyTheme.mintEmeraldLight))
        }
      }
      .padding(20)
      .ipadCenteredColumn(maxWidth: 560)
    }
  }

  private func multiGuesserView(state: GameState) -> some View {
    let announcedCount = state.assignments.filter(\.hasViewed).count
    return VStack(spacing: 12) {
      ScrollView {
        VStack(spacing: 12) {
          VStack(alignment: .leading, spacing: 4) {
            Text(strings.youAreGuesser).font(.caption.weight(.bold)).foregroundStyle(Color(hex: 0x5A3B00))
            Text(state.currentCard.word).font(.title.weight(.black)).foregroundStyle(Color(hex: 0x2B1B00))
            Text(strings.guesserAnnouncedProgress(announcedCount, state.assignments.count))
              .font(.caption)
              .foregroundStyle(Color(hex: 0x4A3100))
          }
          .frame(maxWidth: .infinity, alignment: .leading)
          .padding(16)
          .background(RoundedRectangle(cornerRadius: 22).fill(PartyTheme.sunnyAmber))

          ForEach(state.assignments) { assignment in
            let isSelected = selectedExplainerId == assignment.playerId
            let accent = PartyTheme.partyColor(assignment.avatarColorIndex)
            Button { selectedExplainerId = assignment.playerId } label: {
              VStack(alignment: .leading, spacing: 8) {
                HStack {
                  PlayerAvatar(emoji: assignment.avatarEmoji, colorIndex: assignment.avatarColorIndex, size: 36)
                  VStack(alignment: .leading, spacing: 2) {
                    Text(assignment.playerName).font(.headline).foregroundStyle(.primary)
                    Text(assignment.hasViewed ? strings.announcedStatus : strings.readingStatus)
                      .font(.caption2.weight(.bold))
                      .foregroundStyle(assignment.hasViewed ? PartyTheme.mintEmeraldDark : .secondary)
                  }
                  Spacer()
                  if isSelected { Image(systemName: "checkmark.circle.fill").foregroundStyle(accent) }
                }
                Text(assignment.definition).font(.body).foregroundStyle(.primary).multilineTextAlignment(.leading)
              }
              .padding(14)
              .frame(maxWidth: .infinity, alignment: .leading)
              .background(RoundedRectangle(cornerRadius: 20).fill(isSelected ? accent.opacity(0.14) : Color(.secondarySystemGroupedBackground)))
              .overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(isSelected ? accent : Color.gray.opacity(0.25), lineWidth: isSelected ? 3 : 1))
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
        if let id = selectedExplainerId { viewModel.submitGuess(id) }
      } label: {
        Text(pickedName.map(strings.lockInPick) ?? strings.pickRealDefinition)
          .font(.headline)
          .frame(maxWidth: .infinity)
          .frame(height: 54)
      }
      .buttonStyle(.borderedProminent)
      .tint(PartyTheme.mintEmerald)
      .clipShape(RoundedRectangle(cornerRadius: 18))
      .disabled(selectedExplainerId == nil)
      .padding(.horizontal, 20)
      .padding(.bottom, 12)
      .ipadCenteredColumn()
    }
  }
}

#if DEBUG
struct MultiPhoneView_Previews: PreviewProvider {
  static var previews: some View {
    NavigationStack {
      MultiPhoneView(viewModel: MultiPhoneViewModel(), strings: .english)
    }
    .environmentObject(PreviewData.makeDeckRepo())
    .previewDisplayName("Multi-Phone Hub")
  }
}
#endif
