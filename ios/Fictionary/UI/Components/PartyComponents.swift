import SwiftUI

struct FlipCard<Front: View, Back: View>: View {
  let flipped: Bool
  let front: () -> Front
  let back: () -> Back

  init(flipped: Bool, @ViewBuilder front: @escaping () -> Front, @ViewBuilder back: @escaping () -> Back) {
    self.flipped = flipped
    self.front = front
    self.back = back
  }

  var body: some View {
    ZStack {
      front()
        .opacity(flipped ? 0 : 1)
        .rotation3DEffect(.degrees(flipped ? 180 : 0), axis: (x: 0, y: 1, z: 0), perspective: 0.45)

      back()
        .opacity(flipped ? 1 : 0)
        .rotation3DEffect(.degrees(flipped ? 0 : -180), axis: (x: 0, y: 1, z: 0), perspective: 0.45)
    }
    .animation(.spring(response: 0.48, dampingFraction: 0.82), value: flipped)
  }
}

struct PlayerAvatar: View {
  let emoji: String
  let colorIndex: Int
  var size: CGFloat = 44

  var body: some View {
    let color = PartyTheme.partyColor(colorIndex)
    ZStack {
      Circle()
        .fill(color.opacity(0.18))
      Circle()
        .strokeBorder(color, lineWidth: 2)
      Text(emoji)
        .font(.system(size: size * 0.48))
    }
    .frame(width: size, height: size)
  }
}

struct ScoreDeltaPill: View {
  let delta: Int

  var body: some View {
    if delta != 0 {
      let positive = delta > 0
      Text(positive ? "+\(delta) pts" : "\(delta) pt")
        .font(.caption.weight(.bold))
        .foregroundStyle(positive ? PartyTheme.mintEmeraldDark : PartyTheme.coralPunch)
        .padding(.horizontal, 10)
        .padding(.vertical, 4)
        .background(
          Capsule()
            .fill(positive ? PartyTheme.mintEmeraldLight : PartyTheme.coralPunchLight)
        )
    }
  }
}

struct RoleBadgePill: View {
  let isTruth: Bool
  let strings: AppStrings

  var body: some View {
    let bg = isTruth ? PartyTheme.mintEmeraldLight : PartyTheme.coralPunchLight
    let fg = isTruth ? PartyTheme.mintEmeraldDark : PartyTheme.coralPunch
    Text(isTruth ? strings.truthBadge : strings.bluffBadge)
      .font(.caption.weight(.bold))
      .foregroundStyle(fg)
      .multilineTextAlignment(.center)
      .padding(.horizontal, 14)
      .padding(.vertical, 7)
      .background(Capsule().fill(bg))
      .overlay(Capsule().strokeBorder(fg.opacity(0.45), lineWidth: 1.5))
  }
}

struct WordHeroCard: View {
  let card: WordCard
  let guesser: Player?
  let roundLabel: String
  let isSuddenDeath: Bool
  let strings: AppStrings

  var body: some View {
    VStack(spacing: 14) {
      HStack(spacing: 8) {
        Text(roundLabel)
          .font(.caption.weight(.bold))
          .foregroundStyle(.white)
          .padding(.horizontal, 12)
          .padding(.vertical, 5)
          .background(Capsule().fill(Color.white.opacity(0.22)))

        Text(card.partOfSpeech.uppercased())
          .font(.caption.weight(.bold))
          .foregroundStyle(Color(hex: 0x2B1B00))
          .padding(.horizontal, 12)
          .padding(.vertical, 5)
          .background(Capsule().fill(PartyTheme.sunnyAmber))

        if isSuddenDeath {
          Text(strings.suddenDeathBadge)
            .font(.caption.weight(.bold))
            .foregroundStyle(.white)
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(Capsule().fill(PartyTheme.coralPunch))
        }
      }

      Text(card.word)
        .font(.system(size: 34, weight: .black, design: .rounded))
        .foregroundStyle(.white)
        .multilineTextAlignment(.center)

      if !card.pronunciation.isEmpty {
        Text(card.pronunciation)
          .font(.subheadline.italic())
          .foregroundStyle(Color.white.opacity(0.85))
      }

      if let guesser = guesser {
        HStack(spacing: 10) {
          Text(guesser.avatarEmoji)
            .font(.title3)
          VStack(alignment: .leading, spacing: 2) {
            Text(strings.roundGuesserLabel)
              .font(.caption2.weight(.bold))
              .foregroundStyle(PartyTheme.sunnyAmber)
            Text(guesser.name)
              .font(.headline)
              .foregroundStyle(.white)
          }
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 8)
        .background(RoundedRectangle(cornerRadius: 16).fill(Color.white.opacity(0.16)))
        .overlay(RoundedRectangle(cornerRadius: 16).strokeBorder(Color.white.opacity(0.3), lineWidth: 1))
      }
    }
    .frame(maxWidth: .infinity)
    .padding(24)
    .background(
      RoundedRectangle(cornerRadius: 28)
        .fill(
          LinearGradient(
            colors: [PartyTheme.electricViolet, PartyTheme.electricVioletDark, Color(hex: 0x8E2DE2)],
            startPoint: .topLeading,
            endPoint: .bottomTrailing
          )
        )
    )
    .shadow(color: PartyTheme.electricViolet.opacity(0.3), radius: 12, y: 6)
  }
}

struct RevealPhaseView: View {
  let state: GameState
  let strings: AppStrings
  let canAdvance: Bool
  let waitingLabel: String
  let onNextRound: () -> Void

  var body: some View {
    if let outcome = state.outcome {
      let realAssignment = state.assignments.first { $0.playerId == outcome.realExplainerId }
      let chosenAssignment = state.assignments.first { $0.playerId == outcome.chosenExplainerId }
      let guesser = state.guesser
      let bannerColor = outcome.guesserCorrect ? PartyTheme.mintEmerald : PartyTheme.coralPunch
      let headline = outcome.guesserCorrect
        ? strings.spottedTruthHeadline(guesser.name)
        : strings.fooledGuesserHeadline(chosenAssignment?.playerName ?? "Bluffer", guesser.name)
      let subline = outcome.guesserCorrect
        ? strings.truthOutcomeSub(guesser.name, realAssignment?.playerName ?? "")
        : strings.bluffOutcomeSub(chosenAssignment?.playerName ?? "", guesser.name)

      ScrollView {
        VStack(alignment: .leading, spacing: 14) {
          VStack(spacing: 6) {
            Text(outcome.guesserCorrect ? strings.bullseyeBadge : strings.masterBluffBadge)
              .font(.caption.weight(.bold))
              .foregroundStyle(Color.white.opacity(0.9))
            Text(headline)
              .font(.title2.weight(.heavy))
              .foregroundStyle(.white)
              .multilineTextAlignment(.center)
            Text(subline)
              .font(.subheadline)
              .foregroundStyle(Color.white.opacity(0.92))
              .multilineTextAlignment(.center)
          }
          .frame(maxWidth: .infinity)
          .padding(20)
          .background(RoundedRectangle(cornerRadius: 26).fill(bannerColor))

          VStack(alignment: .leading, spacing: 8) {
            Label(strings.realDefinitionOf(state.currentCard.word), systemImage: "checkmark.circle.fill")
              .font(.caption.weight(.bold))
              .foregroundStyle(PartyTheme.mintEmeraldDark)
            Text(realAssignment?.definition ?? state.currentCard.trueDefinition)
              .font(.body.weight(.semibold))
              .foregroundStyle(Color(hex: 0x0A2E20))
            if let realAssignment = realAssignment {
              Text(strings.heldByPlayer(realAssignment.avatarEmoji, realAssignment.playerName))
                .font(.caption.weight(.semibold))
                .foregroundStyle(PartyTheme.mintEmeraldDark)
            }
          }
          .frame(maxWidth: .infinity, alignment: .leading)
          .padding(18)
          .background(RoundedRectangle(cornerRadius: 22).fill(PartyTheme.mintEmeraldLight))
          .overlay(RoundedRectangle(cornerRadius: 22).strokeBorder(PartyTheme.mintEmerald, lineWidth: 2))

          Text(strings.allRoundCards)
            .font(.headline)

          ForEach(state.assignments) { assignment in
            let isReal = assignment.isRealDefinition
            let wasPicked = assignment.playerId == outcome.chosenExplainerId
            let delta = outcome.scoreDeltas[assignment.playerId] ?? 0
            let border: Color = isReal ? PartyTheme.mintEmerald : (wasPicked ? PartyTheme.coralPunch : Color.gray.opacity(0.25))

            VStack(alignment: .leading, spacing: 8) {
              HStack {
                PlayerAvatar(emoji: assignment.avatarEmoji, colorIndex: assignment.avatarColorIndex, size: 36)
                VStack(alignment: .leading, spacing: 2) {
                  Text(assignment.playerName).font(.headline)
                  HStack(spacing: 6) {
                    Text(isReal ? strings.truthLabel : strings.bluffLabel)
                      .font(.caption2.weight(.bold))
                      .foregroundStyle(isReal ? PartyTheme.mintEmeraldDark : .secondary)
                    if wasPicked {
                      Text(strings.guessersPickTag)
                        .font(.caption2.weight(.bold))
                        .foregroundStyle(PartyTheme.coralPunch)
                    }
                  }
                }
                Spacer()
                ScoreDeltaPill(delta: delta)
              }
              Text(assignment.definition)
                .font(.subheadline)
                .foregroundStyle(.secondary)
            }
            .padding(14)
            .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))
            .overlay(RoundedRectangle(cornerRadius: 20).strokeBorder(border, lineWidth: (isReal || wasPicked) ? 2 : 1))
          }

          Text(strings.scoreboardTitle)
            .font(.headline)

          VStack(spacing: 10) {
            ForEach(Array(state.rankedPlayers.enumerated()), id: \.element.id) { idx, player in
              let delta = outcome.scoreDeltas[player.id] ?? 0
              HStack {
                Text("#\(idx + 1)")
                  .font(.subheadline.weight(.bold))
                  .foregroundStyle(idx == 0 ? PartyTheme.sunnyAmberDark : .secondary)
                  .frame(width: 28, alignment: .leading)
                PlayerAvatar(emoji: player.avatarEmoji, colorIndex: player.avatarColorIndex, size: 34)
                Text(player.name).font(.headline)
                Spacer()
                ScoreDeltaPill(delta: delta)
                Text(strings.pointsShort(player.score))
                  .font(.headline.weight(.heavy))
                  .foregroundStyle(PartyTheme.electricViolet)
              }
            }
          }
          .padding(14)
          .background(RoundedRectangle(cornerRadius: 22).fill(Color(.secondarySystemGroupedBackground)))

          if canAdvance {
            Button(action: onNextRound) {
              Label(
                state.isMatchOverAfterReveal ? strings.seeFinalWinner : strings.nextRound,
                systemImage: state.isMatchOverAfterReveal ? "trophy.fill" : "play.fill"
              )
              .font(.headline)
              .frame(maxWidth: .infinity)
              .frame(height: 54)
            }
            .buttonStyle(.borderedProminent)
            .tint(PartyTheme.electricViolet)
            .clipShape(RoundedRectangle(cornerRadius: 18))
          } else {
            Text(waitingLabel)
              .font(.subheadline.weight(.medium))
              .foregroundStyle(.secondary)
              .frame(maxWidth: .infinity)
              .padding(14)
              .background(RoundedRectangle(cornerRadius: 16).fill(Color(.tertiarySystemFill)))
          }
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 12)
        .ipadCenteredColumn()
      }
    }
  }
}

struct ConfettiView: View {
  private struct Particle {
    let x: Double
    let startY: Double
    let speed: Double
    let size: Double
    let color: Color
  }

  private let particles: [Particle] = (0..<40).map { i in
    Particle(
      x: Double((i * 37 + 13) % 100) / 100.0,
      startY: Double((i * 53 + 7) % 100) / 100.0,
      speed: 0.14 + Double(i % 5) * 0.04,
      size: 8 + Double(i % 4) * 3,
      color: PartyTheme.partyColor(i)
    )
  }

  var body: some View {
    TimelineView(.animation) { timeline in
      let t = timeline.date.timeIntervalSinceReferenceDate
      Canvas { ctx, size in
        for p in particles {
          let progress = (p.startY + t * p.speed).truncatingRemainder(dividingBy: 1.15) - 0.08
          let rect = CGRect(
            x: p.x * size.width,
            y: progress * size.height,
            width: p.size,
            height: p.size * 0.55
          )
          ctx.fill(Path(rect), with: .color(p.color.opacity(0.75)))
        }
      }
    }
    .allowsHitTesting(false)
  }
}

struct GameOverPodiumView: View {
  let state: GameState
  let strings: AppStrings
  let canPlayAgain: Bool
  let exitLabel: String
  let onPlayAgain: () -> Void
  let onExit: () -> Void

  var body: some View {
    let ranked = state.rankedPlayers
    let winner = ranked.first
    let bestBluffer = state.players.max { (state.stats[$0.id]?.successfulBluffs ?? 0) < (state.stats[$1.id]?.successfulBluffs ?? 0) }
    let bestBluffs = bestBluffer.flatMap { state.stats[$0.id]?.successfulBluffs } ?? 0
    let sharpestGuesser = state.players.max { (state.stats[$0.id]?.correctGuesses ?? 0) < (state.stats[$1.id]?.correctGuesses ?? 0) }
    let bestGuesses = sharpestGuesser.flatMap { state.stats[$0.id]?.correctGuesses } ?? 0

    ZStack {
      ConfettiView()
      ScrollView {
        VStack(spacing: 16) {
          if let winner = winner {
            VStack(spacing: 8) {
              Text("🏆").font(.system(size: 46))
              Text(strings.championBadge)
                .font(.caption.weight(.bold))
                .foregroundStyle(Color.white.opacity(0.9))
              Text(winner.avatarEmoji).font(.system(size: 52))
              Text(winner.name)
                .font(.largeTitle.weight(.black))
                .foregroundStyle(.white)
              Text(strings.pointsAndRounds(winner.score, state.roundNumber))
                .font(.headline)
                .foregroundStyle(.white)
                .padding(.horizontal, 16)
                .padding(.vertical, 6)
                .background(Capsule().fill(Color.white.opacity(0.25)))
            }
            .frame(maxWidth: .infinity)
            .padding(24)
            .background(
              RoundedRectangle(cornerRadius: 30)
                .fill(
                  LinearGradient(
                    colors: [PartyTheme.sunnyAmber, Color(hex: 0xFF8C00), PartyTheme.coralPunch],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                  )
                )
            )
          }

          if bestBluffs > 0 || bestGuesses > 0 {
            HStack(spacing: 12) {
              if let bestBluffer = bestBluffer, bestBluffs > 0 {
                VStack(spacing: 4) {
                  Text("🎭").font(.title2)
                  Text(strings.masterBlufferAward).font(.caption2.weight(.bold)).foregroundStyle(PartyTheme.coralPunch)
                  Text(bestBluffer.name).font(.headline).foregroundStyle(Color(hex: 0x3E0012))
                  Text(strings.fooledCount(bestBluffs)).font(.caption).foregroundStyle(PartyTheme.coralPunch)
                }
                .frame(maxWidth: .infinity)
                .padding(14)
                .background(RoundedRectangle(cornerRadius: 20).fill(PartyTheme.coralPunchLight))
              }
              if let sharpestGuesser = sharpestGuesser, bestGuesses > 0 {
                VStack(spacing: 4) {
                  Text("🕵️").font(.title2)
                  Text(strings.truthSeekerAward).font(.caption2.weight(.bold)).foregroundStyle(PartyTheme.mintEmeraldDark)
                  Text(sharpestGuesser.name).font(.headline).foregroundStyle(Color(hex: 0x002B1B))
                  Text(strings.spottedCount(bestGuesses)).font(.caption).foregroundStyle(PartyTheme.mintEmeraldDark)
                }
                .frame(maxWidth: .infinity)
                .padding(14)
                .background(RoundedRectangle(cornerRadius: 20).fill(PartyTheme.mintEmeraldLight))
              }
            }
          }

          VStack(alignment: .leading, spacing: 12) {
            Text(strings.finalStandings).font(.headline)
            ForEach(Array(ranked.enumerated()), id: \.element.id) { idx, player in
              let medal = idx == 0 ? "🥇" : (idx == 1 ? "🥈" : (idx == 2 ? "🥉" : "#\(idx + 1)"))
              HStack {
                Text(medal).frame(width: 30)
                PlayerAvatar(emoji: player.avatarEmoji, colorIndex: player.avatarColorIndex, size: 38)
                VStack(alignment: .leading, spacing: 2) {
                  Text(player.name).font(.headline)
                  if let st = state.stats[player.id] {
                    Text(strings.bluffsAndTruths(st.successfulBluffs, st.correctGuesses))
                      .font(.caption)
                      .foregroundStyle(.secondary)
                  }
                }
                Spacer()
                Text(strings.pointsShort(player.score))
                  .font(.headline.weight(.bold))
                  .foregroundStyle(PartyTheme.electricViolet)
              }
            }
          }
          .padding(16)
          .background(RoundedRectangle(cornerRadius: 24).fill(Color(.secondarySystemGroupedBackground)))

          if canPlayAgain {
            Button(action: onPlayAgain) {
              Label(strings.playAgain, systemImage: "arrow.counterclockwise")
                .font(.headline)
                .frame(maxWidth: .infinity)
                .frame(height: 54)
            }
            .buttonStyle(.borderedProminent)
            .tint(PartyTheme.electricViolet)
            .clipShape(RoundedRectangle(cornerRadius: 18))
          }

          Button(action: onExit) {
            Text(exitLabel)
              .font(.headline)
              .frame(maxWidth: .infinity)
              .frame(height: 50)
          }
          .buttonStyle(.bordered)
          .clipShape(RoundedRectangle(cornerRadius: 18))
        }
        .padding(20)
        .ipadCenteredColumn()
      }
    }
  }
}

struct ScoreboardSheet: View {
  let state: GameState
  let strings: AppStrings
  @Environment(\.dismiss) private var dismiss

  var body: some View {
    NavigationStack {
      List {
        ForEach(Array(state.rankedPlayers.enumerated()), id: \.element.id) { idx, player in
          HStack {
            Text("#\(idx + 1)")
              .font(.headline)
              .frame(width: 28, alignment: .leading)
            PlayerAvatar(emoji: player.avatarEmoji, colorIndex: player.avatarColorIndex, size: 36)
            VStack(alignment: .leading) {
              Text(player.name).font(.headline)
              if player.id == state.guesserId {
                Text(strings.currentGuesserLabel)
                  .font(.caption2.weight(.bold))
                  .foregroundStyle(PartyTheme.sunnyAmberDark)
              }
            }
            Spacer()
            Text(strings.pointsShort(player.score))
              .font(.headline.weight(.bold))
              .foregroundStyle(PartyTheme.electricViolet)
          }
        }
      }
      .navigationTitle(strings.liveScoreboardTitle)
      .toolbar {
        ToolbarItem(placement: .confirmationAction) {
          Button(strings.close) { dismiss() }
        }
      }
    }
  }
}

struct HowToPlaySheet: View {
  let strings: AppStrings
  @Environment(\.dismiss) private var dismiss

  var body: some View {
    NavigationStack {
      ScrollView {
        VStack(alignment: .leading, spacing: 14) {
          ruleRow(step: "1", title: strings.rulesStep1Title, body: strings.rulesStep1Body, color: PartyTheme.electricViolet)
          ruleRow(step: "2", title: strings.rulesStep2Title, body: strings.rulesStep2Body, color: PartyTheme.sunnyAmberDark)
          ruleRow(step: "3", title: strings.rulesStep3Title, body: strings.rulesStep3Body, color: PartyTheme.coralPunch)

          VStack(alignment: .leading, spacing: 8) {
            Text(strings.scoringTwistTitle).font(.headline)
            HStack {
              Text(strings.ruleGuesserRight).font(.subheadline)
              Spacer()
              Text(strings.ruleGuesserRightPts).font(.caption.weight(.bold)).foregroundStyle(PartyTheme.mintEmeraldDark)
            }
            HStack {
              Text(strings.ruleGuesserWrong).font(.subheadline)
              Spacer()
              Text(strings.ruleGuesserWrongPts).font(.caption.weight(.bold)).foregroundStyle(PartyTheme.coralPunch)
            }
            Text(strings.ruleProTip)
              .font(.caption)
              .foregroundStyle(.secondary)
          }
          .padding(16)
          .background(RoundedRectangle(cornerRadius: 20).fill(Color(.secondarySystemGroupedBackground)))

          Button {
            dismiss()
          } label: {
            Text(strings.gotItLetsPlay)
              .font(.headline)
              .frame(maxWidth: .infinity)
              .frame(height: 50)
          }
          .buttonStyle(.borderedProminent)
          .tint(PartyTheme.electricViolet)
          .clipShape(RoundedRectangle(cornerRadius: 16))
        }
        .padding(20)
        .ipadCenteredColumn()
      }
      .navigationTitle(strings.rulesTitle)
      .navigationBarTitleDisplayMode(.inline)
    }
  }

  private func ruleRow(step: String, title: String, body: String, color: Color) -> some View {
    HStack(alignment: .top, spacing: 12) {
      Text(step)
        .font(.headline)
        .foregroundStyle(.white)
        .frame(width: 32, height: 32)
        .background(Circle().fill(color))
      VStack(alignment: .leading, spacing: 4) {
        Text(title).font(.headline)
        Text(body).font(.subheadline).foregroundStyle(.secondary)
      }
    }
  }
}

struct AboutAndPrivacySheet: View {
  @EnvironmentObject private var deckRepo: DeckRepository
  @Environment(\.dismiss) private var dismiss
  let strings: AppStrings
  @State private var showResetConfirm = false
  @State private var resetDone = false

  private var appVersionLabel: String {
    let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "1.0.0"
    let build = Bundle.main.infoDictionary?["CFBundleVersion"] as? String ?? "1"
    return "v\(version) (\(build)) • Beta"
  }

  var body: some View {
    NavigationStack {
      List {
        Section {
          HStack(spacing: 14) {
            Text("🎭")
              .font(.system(size: 38))
              .frame(width: 58, height: 58)
              .background(RoundedRectangle(cornerRadius: 16).fill(PartyTheme.electricVioletLight))
            VStack(alignment: .leading, spacing: 4) {
              Text(strings.appTitle).font(.title3.weight(.bold))
              Text(appVersionLabel).font(.caption.weight(.semibold)).foregroundStyle(PartyTheme.electricViolet)
              Text("English • עברית • Deutsch").font(.caption).foregroundStyle(.secondary)
            }
          }
          .padding(.vertical, 4)
        }

        Section("Privacy & Local Data") {
          Label {
            VStack(alignment: .leading, spacing: 2) {
              Text("No Accounts, No Tracking").font(.subheadline.weight(.semibold))
              Text("Fictionary collects zero personal data, analytics, or advertising identifiers.").font(.caption).foregroundStyle(.secondary)
            }
          } icon: {
            Image(systemName: "hand.raised.fill").foregroundStyle(PartyTheme.mintEmerald)
          }

          Label {
            VStack(alignment: .leading, spacing: 2) {
              Text("Stored Only on Your Device").font(.subheadline.weight(.semibold))
              Text("Your language choice, custom decks, downloaded packs, and played-word history stay strictly on your iPhone or iPad.").font(.caption).foregroundStyle(.secondary)
            }
          } icon: {
            Image(systemName: "lock.shield.fill").foregroundStyle(PartyTheme.electricViolet)
          }

          Label {
            VStack(alignment: .leading, spacing: 2) {
              Text("Local Network (Multi-Phone)").font(.subheadline.weight(.semibold))
              Text("Used only when you host or join a party room over local Wi-Fi or Hotspot. Nothing is sent to external servers.").font(.caption).foregroundStyle(.secondary)
            }
          } icon: {
            Image(systemName: "wifi").foregroundStyle(PartyTheme.skyCyan)
          }
        }

        Section("Support & Data Controls") {
          if let mailURL = URL(string: "mailto:insayt.info@gmail.com?subject=Fictionary%20Beta%20Feedback") {
            Link(destination: mailURL) {
              Label("Contact Support (insayt.info@gmail.com)", systemImage: "envelope.fill")
            }
          }
          Button(role: .destructive) {
            showResetConfirm = true
          } label: {
            Label("Reset Custom Decks, Packs & History", systemImage: "trash")
          }
          if resetDone {
            Text("Local data cleared.").font(.caption).foregroundStyle(PartyTheme.mintEmeraldDark)
          }
        }
      }
      .navigationTitle("About & Privacy")
      .navigationBarTitleDisplayMode(.inline)
      .toolbar {
        ToolbarItem(placement: .confirmationAction) {
          Button(strings.close) { dismiss() }
        }
      }
      .alert("Reset Local Data?", isPresented: $showResetConfirm) {
        Button(strings.cancel, role: .cancel) {}
        Button("Reset", role: .destructive) {
          deckRepo.resetLocalUserData()
          resetDone = true
        }
      } message: {
        Text("This removes custom decks, downloaded extension packs, and played-word history stored on this device. Built-in decks stay intact.")
      }
    }
  }
}

#if DEBUG
struct PartyComponents_Previews: PreviewProvider {
  static var previews: some View {
    Group {
      WordHeroCard(
        card: PreviewData.sampleCard,
        guesser: PreviewData.samplePlayers.first,
        roundLabel: "Round 3 of 8",
        isSuddenDeath: false,
        strings: .english
      )
      .padding()
      .previewDisplayName("Word Hero Card")

      RevealPhaseView(
        state: PreviewData.sampleGameState(phase: .reveal, guesserCorrect: true),
        strings: .english,
        canAdvance: true,
        waitingLabel: "",
        onNextRound: {}
      )
      .previewDisplayName("Reveal • Bullseye")

      RevealPhaseView(
        state: PreviewData.sampleGameState(phase: .reveal, guesserCorrect: false),
        strings: .english,
        canAdvance: true,
        waitingLabel: "",
        onNextRound: {}
      )
      .preferredColorScheme(.dark)
      .previewDisplayName("Reveal • Master Bluff (Dark)")

      GameOverPodiumView(
        state: PreviewData.sampleGameState(phase: .gameOver, guesserCorrect: true),
        strings: .english,
        canPlayAgain: true,
        exitLabel: "Back to Home",
        onPlayAgain: {},
        onExit: {}
      )
      .previewDisplayName("Winner Podium")
    }
  }
}
#endif
