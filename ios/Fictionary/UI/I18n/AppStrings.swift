import Foundation

struct AppStrings {
  let appTitle: String
  let heroBadge: String
  let heroTagline: String
  let decksAndWordsReady: (Int, Int) -> String
  let chooseGameMode: String
  let singlePhoneTitle: String
  let singlePhoneSubtitle: String
  let singlePhoneBadge: String
  let multiPhoneTitle: String
  let multiPhoneSubtitle: String
  let multiPhoneBadge: String
  let wordDecksTitle: String
  let wordDecksSubtitle: (Int) -> String
  let packStoreTitle: String
  let packStoreSubtitle: String
  let howToPlayTitle: String
  let howToPlaySubtitle: String
  let languageDialogTitle: String
  let languageDialogSubtitle: String
  let close: String
  let cancel: String
  let save: String
  let delete: String

  let singlePhoneSetupTitle: String
  let playersHeader: (Int, Int) -> String
  let tapAvatarHint: String
  let addPlayer: String
  let playerPlaceholder: (Int) -> String
  let matchEndHeader: String
  let fixedRounds: String
  let targetScore: String
  let fullRotationsInfo: (Int) -> String
  let rotationLabel: (Int, Int) -> String
  let firstToPointsInfo: (Int) -> String
  let pointsShort: (Int) -> String
  let wordDecksHeader: String
  let showAllLanguages: String
  let dealTheCards: (Int) -> String

  let roundOfTotal: (Int, Int) -> String
  let roundWithGoal: (Int, Int) -> String
  let roundGuesserLabel: String
  let suddenDeathBadge: String
  let howRoundPlaysTitle: String
  let howRoundPlaysBody: (Int, String) -> String
  let passToPlayer: (String) -> String
  let explainerProgress: (Int, Int) -> String
  let wordColon: (String) -> String
  let eyesOnly: String
  let noPeekingHint: (String) -> String
  let tapCardToFlip: String
  let playerCardTitle: (String) -> String
  let truthBadge: String
  let bluffBadge: String
  let announceAloudHint: String
  let hideAndHandToGuesser: (String) -> String
  let hideAndPassNext: (String) -> String
  let guesserTurnTitle: (String) -> String
  let whichDefinitionReal: (String) -> String
  let lockInPick: (String) -> String
  let tapDefinitionAbove: String
  let leaveMatchTitle: String
  let leaveMatchBody: String
  let leave: String
  let keepPlaying: String

  let bullseyeBadge: String
  let masterBluffBadge: String
  let spottedTruthHeadline: (String) -> String
  let fooledGuesserHeadline: (String, String) -> String
  let truthOutcomeSub: (String, String) -> String
  let bluffOutcomeSub: (String, String) -> String
  let realDefinitionOf: (String) -> String
  let heldByPlayer: (String, String) -> String
  let allRoundCards: String
  let truthLabel: String
  let bluffLabel: String
  let guessersPickTag: String
  let scoreboardTitle: String
  let liveScoreboardTitle: String
  let currentGuesserLabel: String
  let seeFinalWinner: String
  let nextRound: String
  let waitingHostNextRound: String
  let championBadge: String
  let pointsAndRounds: (Int, Int) -> String
  let masterBlufferAward: String
  let truthSeekerAward: String
  let fooledCount: (Int) -> String
  let spottedCount: (Int) -> String
  let finalStandings: String
  let bluffsAndTruths: (Int, Int) -> String
  let playAgain: String
  let backToHome: String
  let backToLobby: String
  let leaveRoom: String

  let multiPhoneHeader: String
  let hostLobbyTitle: String
  let joinedRoomTitle: String
  let yourNameLabel: String
  let hostARoom: String
  let joinARoom: String
  let localWifiHostTitle: String
  let localWifiHostHint: String
  let openRoomOnWifi: String
  let nearbyRooms: String
  let scan: String
  let searchingWifi: String
  let noRoomsFound: String
  let noRoomsHint: String
  let directConnectTitle: String
  let directConnectHint: String
  let connectToHost: String
  let join: String
  let roomCodeLabel: String
  let wifiAddressLabel: (String, Int) -> String
  let autoDiscoverableHint: String
  let matchModeLabel: String
  let decksLabel: String
  let playersInRoom: (Int, Int) -> String
  let hostBadge: String
  let youSuffix: String
  let startGame: String
  let waitingMorePlayers: (Int) -> String
  let waitingHostStart: String
  let youAreGuesser: String
  let youAreExplainer: String
  let guesserWaitHint: String
  let explainerWaitHint: String
  let dealCardsEveryone: String
  let waitingHostDeal: String
  let yourSecretCard: String
  let hideCard: String
  let showCard: String
  let cardHidden: String
  let tapToFlipBack: String
  let announceToGuesserHint: (String) -> String
  let announcedButton: String
  let announcedDoneBanner: (String) -> String
  let announcedStatus: String
  let readingStatus: String
  let guesserAnnouncedProgress: (Int, Int) -> String
  let pickRealDefinition: String
  let closeRoomConfirmTitle: String
  let leaveRoomConfirmTitle: String
  let closeRoomConfirmBody: String
  let leaveRoomConfirmBody: String
  let closeRoom: String
  let stay: String
  let joiningRoom: String
  let connectionInterrupted: String
  let backToMultiPhone: String

  let decksScreenTitle: String
  let newCustomDeck: String
  let yourCustomDecks: String
  let downloadedPacksSection: String
  let builtInDecksSection: (Int) -> String
  let customBadge: String
  let packBadge: String
  let wordCountLabel: (Int) -> String
  let spoilerShieldTitle: String
  let spoilerShieldBody: String
  let peekAtWords: (Int) -> String
  let hideSpoilers: String
  let addWordCard: String
  let exportPack: String
  let packStoreHeader: String
  let allLanguagesChip: String
  let importFromUrl: String
  let importFromFile: String
  let catalogUrlSettings: String
  let freeBadge: String
  let downloadPack: String
  let updatePack: String
  let installedBadge: String
  let uninstall: String
  let unlockPremium: (String) -> String
  let packInstalledMsg: (String) -> String

  let rulesTitle: String
  let rulesStep1Title: String
  let rulesStep1Body: String
  let rulesStep2Title: String
  let rulesStep2Body: String
  let rulesStep3Title: String
  let rulesStep3Body: String
  let scoringTwistTitle: String
  let ruleGuesserRight: String
  let ruleGuesserRightPts: String
  let ruleGuesserWrong: String
  let ruleGuesserWrongPts: String
  let ruleProTip: String
  let gotItLetsPlay: String

  static func forLanguage(_ language: AppLanguage) -> AppStrings {
    switch language {
    case .english: return english
    case .hebrew: return hebrew
    case .german: return german
    }
  }

  static let english = AppStrings(
    appTitle: "Fictionary",
    heroBadge: "THE BLUFFING WORD GAME",
    heroTagline: "Real words. Wild bluffs.\nSpot the truth or fool your friends!",
    decksAndWordsReady: { d, w in "\(d) decks • \(w) words ready" },
    chooseGameMode: "Choose Game Mode",
    singlePhoneTitle: "Single Phone",
    singlePhoneSubtitle: "Pass & Play around the table with secret 3D flip cards",
    singlePhoneBadge: "3–8 PLAYERS",
    multiPhoneTitle: "Multi-Phone",
    multiPhoneSubtitle: "Same Wi-Fi or Hotspot — iPhone & Android cross-play!",
    multiPhoneBadge: "LOCAL WI-FI",
    wordDecksTitle: "Word Decks",
    wordDecksSubtitle: { w in "\(w) active cards • Editor" },
    packStoreTitle: "Extension Packs",
    packStoreSubtitle: "Download, import & share packs",
    howToPlayTitle: "How to Play",
    howToPlaySubtitle: "Bluffing & +2/-1 rules",
    languageDialogTitle: "Choose Language",
    languageDialogSubtitle: "Switches both app menus and your active word decks.",
    close: "Close",
    cancel: "Cancel",
    save: "Save",
    delete: "Delete",
    singlePhoneSetupTitle: "Single-Phone Setup",
    playersHeader: { c, m in "Players (\(c)/\(m))" },
    tapAvatarHint: "Tap an avatar to change emoji & color",
    addPlayer: "Add",
    playerPlaceholder: { i in "Player \(i)" },
    matchEndHeader: "How Should the Match End?",
    fixedRounds: "Fixed Rounds",
    targetScore: "Target Score",
    fullRotationsInfo: { tot in "Full Guesser Rotations (\(tot) total rounds)" },
    rotationLabel: { r, tot in "\(r) \(r == 1 ? "rotation" : "rotations") (\(tot) rds)" },
    firstToPointsInfo: { pts in "First player to reach \(pts) points wins!" },
    pointsShort: { pts in "\(pts) pts" },
    wordDecksHeader: "Word Decks",
    showAllLanguages: "Show all languages",
    dealTheCards: { w in "Deal the Cards! (\(w) words)" },
    roundOfTotal: { c, t in "Round \(c) of \(t)" },
    roundWithGoal: { c, g in "Round \(c) • Goal \(g) pts" },
    roundGuesserLabel: "ROUND GUESSER",
    suddenDeathBadge: "SUDDEN DEATH",
    howRoundPlaysTitle: "How this round plays",
    howRoundPlaysBody: { c, g in
      "1. Pass the phone to each of the \(c) Explainers so they can secretly flip their definition card and announce it aloud.\n2. Only ONE card holds the real definition!\n3. Finally, \(g) picks who they think holds the truth."
    },
    passToPlayer: { n in "Pass to \(n)" },
    explainerProgress: { c, t in "Explainer \(c) of \(t)" },
    wordColon: { w in "Word: \(w)" },
    eyesOnly: "EYES ONLY",
    noPeekingHint: { g in "Make sure \(g) and other players aren't peeking!" },
    tapCardToFlip: "Tap Card to Flip & Read",
    playerCardTitle: { n in "\(n)'s Card" },
    truthBadge: "TRUTH CARD • Avoid getting picked (-1)",
    bluffBadge: "BLUFF CARD • Convince the guesser (+2)",
    announceAloudHint: "Announce this definition aloud now, then hide your card before passing!",
    hideAndHandToGuesser: { n in "Hide & Hand to \(n)!" },
    hideAndPassNext: { n in "Hide & Pass to \(n)" },
    guesserTurnTitle: { n in "\(n)'s Turn to Guess!" },
    whichDefinitionReal: { w in "Which definition of “\(w)” is real?" },
    lockInPick: { n in "Lock In \(n)'s Definition!" },
    tapDefinitionAbove: "Tap a Definition Above",
    leaveMatchTitle: "Leave this match?",
    leaveMatchBody: "Current scores and round progress will be lost.",
    leave: "Leave",
    keepPlaying: "Keep Playing",
    bullseyeBadge: "🎯 BULLSEYE!",
    masterBluffBadge: "🎭 MASTER BLUFF!",
    spottedTruthHeadline: { g in "\(g) spotted the truth!" },
    fooledGuesserHeadline: { b, g in "\(b) fooled \(g)!" },
    truthOutcomeSub: { g, r in "\(g) earns +2 pts • \(r) takes -1 pt" },
    bluffOutcomeSub: { b, g in "\(b) earns +2 pts • \(g) takes -1 pt" },
    realDefinitionOf: { w in "REAL DEFINITION OF \(w.uppercased())" },
    heldByPlayer: { e, n in "Held by \(e) \(n)" },
    allRoundCards: "All Round Cards",
    truthLabel: "TRUTH",
    bluffLabel: "BLUFF",
    guessersPickTag: "• GUESSER'S PICK",
    scoreboardTitle: "Scoreboard",
    liveScoreboardTitle: "Live Scoreboard",
    currentGuesserLabel: "Current Guesser",
    seeFinalWinner: "See Final Winner!",
    nextRound: "Next Round",
    waitingHostNextRound: "Waiting for host to start the next round...",
    championBadge: "FICTIONARY CHAMPION",
    pointsAndRounds: { p, r in "\(p) points • \(r) rounds" },
    masterBlufferAward: "MASTER BLUFFER",
    truthSeekerAward: "TRUTH SEEKER",
    fooledCount: { n in "\(n) fooled" },
    spottedCount: { n in "\(n) spotted" },
    finalStandings: "Final Standings",
    bluffsAndTruths: { b, t in "\(b) bluffs • \(t) truths found" },
    playAgain: "Play Again",
    backToHome: "Back to Home",
    backToLobby: "Back to Room Lobby",
    leaveRoom: "Leave Room",
    multiPhoneHeader: "Multi-Phone Wi-Fi",
    hostLobbyTitle: "Host Lobby",
    joinedRoomTitle: "Joined Room",
    yourNameLabel: "Your Name (tap avatar to change)",
    hostARoom: "Host a Room",
    joinARoom: "Join a Room",
    localWifiHostTitle: "Local Wi-Fi / Hotspot (iOS + Android)",
    localWifiHostHint: "Connect all phones to the same Wi-Fi or Personal Hotspot. Works offline and across iPhone & Android!",
    openRoomOnWifi: "Open Room on Wi-Fi",
    nearbyRooms: "Nearby Rooms",
    scan: "Scan",
    searchingWifi: "Searching your Wi-Fi for Fictionary rooms...",
    noRoomsFound: "No rooms found yet",
    noRoomsHint: "Ask the host to open a room, or enter their IP:Port below.",
    directConnectTitle: "Direct Connect (Hotspot / Manual)",
    directConnectHint: "Type the Wi-Fi Address shown on the Host's lobby screen.",
    connectToHost: "Connect to Host",
    join: "Join",
    roomCodeLabel: "ROOM CODE",
    wifiAddressLabel: { ip, port in "Wi-Fi Address: \(ip):\(port)" },
    autoDiscoverableHint: "✅ Auto-discoverable on same Wi-Fi (Bonjour)",
    matchModeLabel: "Match Mode",
    decksLabel: "Decks",
    playersInRoom: { c, m in "Players in Room (\(c)/\(m))" },
    hostBadge: "HOST",
    youSuffix: " (You)",
    startGame: "Start Game!",
    waitingMorePlayers: { n in "Waiting for \(n) more player\(n == 1 ? "" : "s")..." },
    waitingHostStart: "Waiting for the host to deal the cards...",
    youAreGuesser: "🕵️ You're the Guesser this round!",
    youAreExplainer: "🎭 You're an Explainer this round!",
    guesserWaitHint: "Listen closely as each player announces the definition on their phone, then pick the real one!",
    explainerWaitHint: "You'll receive your secret definition card right on your screen. Read it aloud with a straight face!",
    dealCardsEveryone: "Deal Cards to Everyone!",
    waitingHostDeal: "Waiting for host to deal cards...",
    yourSecretCard: "Your Secret Card",
    hideCard: "Hide Card",
    showCard: "Show Card",
    cardHidden: "Card Hidden",
    tapToFlipBack: "Tap to flip back",
    announceToGuesserHint: { g in "Announce your definition aloud so \(g) can hear it!" },
    announcedButton: "I Announced My Definition!",
    announcedDoneBanner: { g in "✅ Announced! Waiting for \(g) to pick a definition..." },
    announcedStatus: "Announced",
    readingStatus: "Reading...",
    guesserAnnouncedProgress: { d, t in "\(d) of \(t) explainers marked announced. Listen aloud, then tap the real definition!" },
    pickRealDefinition: "Pick the Real Definition",
    closeRoomConfirmTitle: "Close room for everyone?",
    leaveRoomConfirmTitle: "Leave this room?",
    closeRoomConfirmBody: "All connected players will be disconnected.",
    leaveRoomConfirmBody: "You will disconnect from the host's room.",
    closeRoom: "Close Room",
    stay: "Stay",
    joiningRoom: "Joining room over Wi-Fi...",
    connectionInterrupted: "Connection Interrupted",
    backToMultiPhone: "Back to Multi-Phone",
    decksScreenTitle: "Word Decks & Editor",
    newCustomDeck: "New Custom Deck",
    yourCustomDecks: "Your Custom Decks",
    downloadedPacksSection: "Downloaded Extension Packs",
    builtInDecksSection: { w in "Curated Built-in Decks (\(w) words)" },
    customBadge: "CUSTOM",
    packBadge: "PACK",
    wordCountLabel: { n in "\(n) word\(n == 1 ? "" : "s")" },
    spoilerShieldTitle: "Spoiler Shield Active",
    spoilerShieldBody: "Definitions are hidden so you don't accidentally spoil future rounds!",
    peekAtWords: { n in "Peek at All \(n) Words" },
    hideSpoilers: "Hide Spoilers Again",
    addWordCard: "Add Word Card",
    exportPack: "Export Pack",
    packStoreHeader: "Extension Packs",
    allLanguagesChip: "All",
    importFromUrl: "Import URL",
    importFromFile: "Import File",
    catalogUrlSettings: "Catalog Source",
    freeBadge: "FREE",
    downloadPack: "Download",
    updatePack: "Update",
    installedBadge: "INSTALLED",
    uninstall: "Uninstall",
    unlockPremium: { p in "Unlock (\(p))" },
    packInstalledMsg: { n in "Installed '\(n)'!" },
    rulesTitle: "How to Play Fictionary",
    rulesStep1Title: "A Mystery Word Appears",
    rulesStep1Body: "Each round, one player is the Guesser and everyone else is an Explainer. An obscure real word is dealt to the table.",
    rulesStep2Title: "Every Explainer Gets a Card",
    rulesStep2Body: "Only ONE Explainer gets the real dictionary definition. Every other Explainer gets a sneaky fake definition! Read yours aloud with your best poker face.",
    rulesStep3Title: "The Guesser Picks a Card",
    rulesStep3Body: "After hearing every definition, the Guesser picks which Explainer they think has the real definition.",
    scoringTwistTitle: "Scoring Twist",
    ruleGuesserRight: "Guesser picks the REAL card:",
    ruleGuesserRightPts: "Guesser +2 | Truth -1",
    ruleGuesserWrong: "Guesser picks a BLUFF card:",
    ruleGuesserWrongPts: "Bluffer +2 | Guesser -1",
    ruleProTip: "Tip: If you hold the TRUTH card, sound slightly suspicious so you don't lose a point! If you hold a BLUFF card, sell it with total confidence!",
    gotItLetsPlay: "Got It, Let's Play!"
  )

  static let hebrew = AppStrings(
    appTitle: "פיקשנרי",
    heroBadge: "משחק ההגדרות והבלופים",
    heroTagline: "מילים אמיתיות. בלופים מטורפים.\nזהו את האמת או עבדו על החברים!",
    decksAndWordsReady: { d, w in "\(d) חבילות • \(w) מילים מוכנות" },
    chooseGameMode: "בחרו מצב משחק",
    singlePhoneTitle: "טלפון אחד",
    singlePhoneSubtitle: "מעבירים טלפון מסביב לשולחן עם קלפים סודיים",
    singlePhoneBadge: "3–8 שחקנים",
    multiPhoneTitle: "מרובה טלפונים",
    multiPhoneSubtitle: "באותה רשת Wi-Fi או נקודה חמה — עובד בין אייפון לאנדרואיד!",
    multiPhoneBadge: "WI-FI מקומי",
    wordDecksTitle: "חבילות מילים",
    wordDecksSubtitle: { w in "\(w) קלפים פעילים • עורך" },
    packStoreTitle: "חבילות הרחבה",
    packStoreSubtitle: "הורדה, ייבוא ושיתוף חבילות",
    howToPlayTitle: "איך משחקים",
    howToPlaySubtitle: "חוקי הבלוף והניקוד +2/-1",
    languageDialogTitle: "בחירת שפה",
    languageDialogSubtitle: "מחליף גם את שפת הממשק וגם את חבילות המילים הפעילות.",
    close: "סגור",
    cancel: "ביטול",
    save: "שמור",
    delete: "מחק",
    singlePhoneSetupTitle: "הגדרת משחק בטלפון אחד",
    playersHeader: { c, m in "שחקנים (\(c)/\(m))" },
    tapAvatarHint: "לחצו על אווטאר כדי להחליף אימוג'י וצבע",
    addPlayer: "הוסף",
    playerPlaceholder: { i in "שחקן \(i)" },
    matchEndHeader: "איך המשחק מסתיים?",
    fixedRounds: "מספר סיבובים",
    targetScore: "ניקוד יעד",
    fullRotationsInfo: { tot in "סבבי ניחוש מלאים (\(tot) סיבובים בסה\"כ)" },
    rotationLabel: { r, tot in "\(r) \(r == 1 ? "סבב" : "סבבים") (\(tot) סיבובים)" },
    firstToPointsInfo: { pts in "השחקן הראשון שמגיע ל-\(pts) נקודות מנצח!" },
    pointsShort: { pts in "\(pts) נק'" },
    wordDecksHeader: "חבילות מילים",
    showAllLanguages: "הצג את כל השפות",
    dealTheCards: { w in "חלקו קלפים! (\(w) מילים)" },
    roundOfTotal: { c, t in "סיבוב \(c) מתוך \(t)" },
    roundWithGoal: { c, g in "סיבוב \(c) • יעד \(g) נק'" },
    roundGuesserLabel: "המנחש הסיבוב",
    suddenDeathBadge: "שובר שוויון",
    howRoundPlaysTitle: "מהלך הסיבוב",
    howRoundPlaysBody: { c, g in
      "1. העבירו את הטלפון לכל אחד מ-\(c) המסבירים כדי שיהפוך את הקלף בסוד ויקריא בקול.\n2. רק קלף אחד מכיל את ההגדרה האמיתית!\n3. בסוף, \(g) בוחר מי לדעתו מחזיק באמת."
    },
    passToPlayer: { n in "העבירו ל-\(n)" },
    explainerProgress: { c, t in "מסביר \(c) מתוך \(t)" },
    wordColon: { w in "מילה: \(w)" },
    eyesOnly: "לעיניך בלבד",
    noPeekingHint: { g in "ודאו ש-\(g) ושאר השחקנים לא מציצים!" },
    tapCardToFlip: "לחצו להפוך ולקרוא",
    playerCardTitle: { n in "הקלף של \(n)" },
    truthBadge: "קלף אמת • נסו שלא יבחרו בכם (-1)",
    bluffBadge: "קלף בלוף • שכנעו את המנחש (+2)",
    announceAloudHint: "הקריאו את ההגדרה בקול ואז הסתירו את הקלף לפני ההעברה!",
    hideAndHandToGuesser: { n in "הסתר והעבר ל-\(n)!" },
    hideAndPassNext: { n in "הסתר והעבר ל-\(n)" },
    guesserTurnTitle: { n in "התור של \(n) לנחש!" },
    whichDefinitionReal: { w in "איזו הגדרה של ״\(w)״ אמיתית?" },
    lockInPick: { n in "נעילת בחירה: \(n)!" },
    tapDefinitionAbove: "בחרו הגדרה למעלה",
    leaveMatchTitle: "לצאת מהמשחק?",
    leaveMatchBody: "הניקוד וההתקדמות הנוכחיים יאבדו.",
    leave: "צא",
    keepPlaying: "המשך לשחק",
    bullseyeBadge: "🎯 בול במטרה!",
    masterBluffBadge: "🎭 בלוף מושלם!",
    spottedTruthHeadline: { g in "\(g) זיהה את האמת!" },
    fooledGuesserHeadline: { b, g in "\(b) עבד על \(g)!" },
    truthOutcomeSub: { g, r in "\(g) מקבל +2 נק' • \(r) מקבל -1" },
    bluffOutcomeSub: { b, g in "\(b) מקבל +2 נק' • \(g) מקבל -1" },
    realDefinitionOf: { w in "ההגדרה האמיתית של \(w)" },
    heldByPlayer: { e, n in "הייתה אצל \(e) \(n)" },
    allRoundCards: "כל קלפי הסיבוב",
    truthLabel: "אמת",
    bluffLabel: "בלוף",
    guessersPickTag: "• בחירת המנחש",
    scoreboardTitle: "טבלת ניקוד",
    liveScoreboardTitle: "ניקוד עדכני",
    currentGuesserLabel: "המנחש הנוכחי",
    seeFinalWinner: "להכתרת המנצח!",
    nextRound: "לסיבוב הבא",
    waitingHostNextRound: "ממתינים למארח להתחיל את הסיבוב הבא...",
    championBadge: "אלוף פיקשנרי",
    pointsAndRounds: { p, r in "\(p) נקודות • \(r) סיבובים" },
    masterBlufferAward: "אלוף הבלופים",
    truthSeekerAward: "גלאי האמת",
    fooledCount: { n in "\(n) נפלו בפח" },
    spottedCount: { n in "\(n) זיהויים" },
    finalStandings: "דירוג סופי",
    bluffsAndTruths: { b, t in "\(b) בלופים • \(t) אמתות" },
    playAgain: "שחקו שוב",
    backToHome: "חזרה לבית",
    backToLobby: "חזרה לחדר",
    leaveRoom: "עזוב חדר",
    multiPhoneHeader: "מרובה טלפונים Wi-Fi",
    hostLobbyTitle: "חדר מארח",
    joinedRoomTitle: "חדר משחק",
    yourNameLabel: "השם שלך (לחצו על האווטאר לשינוי)",
    hostARoom: "פתח חדר",
    joinARoom: "הצטרף לחדר",
    localWifiHostTitle: "אירוח ב-Wi-Fi (אייפון + אנדרואיד)",
    localWifiHostHint: "חברו את כל הטלפונים לאותה רשת Wi-Fi או נקודה חמה. עובד ללא אינטרנט ובין iOS לאנדרואיד!",
    openRoomOnWifi: "פתח חדר ב-Wi-Fi",
    nearbyRooms: "חדרים קרובים",
    scan: "סרוק",
    searchingWifi: "מחפש חדרי פיקשנרי ברשת...",
    noRoomsFound: "לא נמצאו חדרים עדיין",
    noRoomsHint: "בקשו מהמארח לפתוח חדר, או הזינו את כתובת ה-IP למטה.",
    directConnectTitle: "חיבור ישיר (נקודה חמה / ידני)",
    directConnectHint: "הקלידו את כתובת ה-Wi-Fi שמופיעה במסך המארח.",
    connectToHost: "התחבר למארח",
    join: "הצטרף",
    roomCodeLabel: "קוד חדר",
    wifiAddressLabel: { ip, port in "כתובת Wi-Fi: \(ip):\(port)" },
    autoDiscoverableHint: "✅ זמין לגילוי אוטומטי ב-Wi-Fi",
    matchModeLabel: "סוג משחק",
    decksLabel: "חבילות",
    playersInRoom: { c, m in "שחקנים בחדר (\(c)/\(m))" },
    hostBadge: "מארח",
    youSuffix: " (את/ה)",
    startGame: "התחל משחק!",
    waitingMorePlayers: { n in "ממתינים לעוד \(n) שחקנים..." },
    waitingHostStart: "ממתינים למארח שיתחיל את המשחק...",
    youAreGuesser: "🕵️ את/ה המנחש בסיבוב הזה!",
    youAreExplainer: "🎭 את/ה מסביר בסיבוב הזה!",
    guesserWaitHint: "הקשיבו היטב להגדרות שהשחקנים מקריאים ובחרו את האמיתית!",
    explainerWaitHint: "תקבלו קלף הגדרה סודי למסך שלכם. הקריאו ברצינות!",
    dealCardsEveryone: "חלק קלפים לכולם!",
    waitingHostDeal: "ממתינים למארח לחלק קלפים...",
    yourSecretCard: "הקלף הסודי שלך",
    hideCard: "הסתר קלף",
    showCard: "הצג קלף",
    cardHidden: "הקלף מוסתר",
    tapToFlipBack: "לחצו להפוך חזרה",
    announceToGuesserHint: { g in "הקריאו את ההגדרה בקול כדי ש-\(g) ישמע!" },
    announcedButton: "הקראתי את ההגדרה שלי!",
    announcedDoneBanner: { g in "✅ סומן! ממתינים ש-\(g) יבחר..." },
    announcedStatus: "הוקרא",
    readingStatus: "קורא...",
    guesserAnnouncedProgress: { d, t in "\(d) מתוך \(t) מסבירים סיימו להקריא. בחרו את ההגדרה האמיתית!" },
    pickRealDefinition: "בחרו את ההגדרה האמיתית",
    closeRoomConfirmTitle: "לסגור את החדר לכולם?",
    leaveRoomConfirmTitle: "לעזוב את החדר?",
    closeRoomConfirmBody: "כל השחקנים המחוברים ינותקו.",
    leaveRoomConfirmBody: "תתנתקו מהחדר של המארח.",
    closeRoom: "סגור חדר",
    stay: "הישאר",
    joiningRoom: "מתחבר לחדר ב-Wi-Fi...",
    connectionInterrupted: "החיבור נותק",
    backToMultiPhone: "חזרה למרובה טלפונים",
    decksScreenTitle: "חבילות מילים ועורך",
    newCustomDeck: "חבילה חדשה",
    yourCustomDecks: "החבילות האישיות שלך",
    downloadedPacksSection: "חבילות הרחבה שהורדו",
    builtInDecksSection: { w in "חבילות מובנות (\(w) מילים)" },
    customBadge: "אישית",
    packBadge: "הרחבה",
    wordCountLabel: { n in "\(n) מילים" },
    spoilerShieldTitle: "מגן ספוילרים פעיל",
    spoilerShieldBody: "ההגדרות מוסתרות כדי לא להרוס סיבובים באים!",
    peekAtWords: { n in "הציצו בכל \(n) המילים" },
    hideSpoilers: "הסתר שוב",
    addWordCard: "הוסף מילה",
    exportPack: "ייצוא חבילה",
    packStoreHeader: "חבילות הרחבה",
    allLanguagesChip: "הכל",
    importFromUrl: "ייבוא מקישור",
    importFromFile: "ייבוא קובץ",
    catalogUrlSettings: "מקור קטלוג",
    freeBadge: "חינם",
    downloadPack: "הורד",
    updatePack: "עדכן",
    installedBadge: "מותקן",
    uninstall: "הסר",
    unlockPremium: { p in "פתיחה (\(p))" },
    packInstalledMsg: { n in "'\(n)' הותקנה בהצלחה!" },
    rulesTitle: "איך משחקים פיקשנרי",
    rulesStep1Title: "מילה מסתורית נחשפת",
    rulesStep1Body: "בכל סיבוב שחקן אחד הוא המנחש והשאר מסבירים. מילה נדירה אמיתית עולה לשולחן.",
    rulesStep2Title: "כל מסביר מקבל קלף",
    rulesStep2Body: "רק מסביר אחד מקבל את ההגדרה האמיתית. כל השאר מקבלים הגדרה מזויפת! הקריאו בקול עם פרצוף פוקר.",
    rulesStep3Title: "המנחש בוחר קלף",
    rulesStep3Body: "לאחר ששמע את כולם, המנחש בוחר בהגדרה שלדעתו היא האמיתית.",
    scoringTwistTitle: "טוויסט הניקוד",
    ruleGuesserRight: "המנחש צדק:",
    ruleGuesserRightPts: "מנחש +2 | אמת -1",
    ruleGuesserWrong: "המנחש נפל בבלוף:",
    ruleGuesserWrongPts: "בלופר +2 | מנחש -1",
    ruleProTip: "טיפ: אם יש לכם קלף אמת, תישמעו קצת חשודים כדי שלא תפסידו נקודה! ובבלוף — תמכרו אותו בביטחון מלא!",
    gotItLetsPlay: "הבנתי, בואו נשחק!"
  )

  static let german = AppStrings(
    appTitle: "Fictionary",
    heroBadge: "DAS BLUFF-WORTSPIEL",
    heroTagline: "Echte Wörter. Wilde Bluffs.\nFinde die Wahrheit oder täusche deine Freunde!",
    decksAndWordsReady: { d, w in "\(d) Decks • \(w) Wörter bereit" },
    chooseGameMode: "Spielmodus wählen",
    singlePhoneTitle: "Ein Handy",
    singlePhoneSubtitle: "Reihum am Tisch mit geheimen 3D-Wendekarten",
    singlePhoneBadge: "3–8 SPIELER",
    multiPhoneTitle: "Mehrere Handys",
    multiPhoneSubtitle: "Im selben WLAN oder Hotspot — iPhone & Android Cross-Play!",
    multiPhoneBadge: "LOKALES WLAN",
    wordDecksTitle: "Wort-Decks",
    wordDecksSubtitle: { w in "\(w) aktive Karten • Editor" },
    packStoreTitle: "Erweiterungspakete",
    packStoreSubtitle: "Pakete laden, importieren & teilen",
    howToPlayTitle: "Spielregeln",
    howToPlaySubtitle: "Bluffen & +2/-1 Punkte",
    languageDialogTitle: "Sprache wählen",
    languageDialogSubtitle: "Wechselt sowohl die App-Sprache als auch die aktiven Wort-Decks.",
    close: "Schließen",
    cancel: "Abbrechen",
    save: "Speichern",
    delete: "Löschen",
    singlePhoneSetupTitle: "Einzelhandy-Setup",
    playersHeader: { c, m in "Spieler (\(c)/\(m))" },
    tapAvatarHint: "Avatar antippen für Emoji & Farbe",
    addPlayer: "Hinzufügen",
    playerPlaceholder: { i in "Spieler \(i)" },
    matchEndHeader: "Wie endet die Partie?",
    fixedRounds: "Feste Runden",
    targetScore: "Zielpunktzahl",
    fullRotationsInfo: { tot in "Volle Rater-Durchgänge (\(tot) Runden gesamt)" },
    rotationLabel: { r, tot in "\(r) \(r == 1 ? "Durchgang" : "Durchgänge") (\(tot) Rd.)" },
    firstToPointsInfo: { pts in "Wer zuerst \(pts) Punkte erreicht, gewinnt!" },
    pointsShort: { pts in "\(pts) Pkt." },
    wordDecksHeader: "Wort-Decks",
    showAllLanguages: "Alle Sprachen zeigen",
    dealTheCards: { w in "Karten austeilen! (\(w) Wörter)" },
    roundOfTotal: { c, t in "Runde \(c) von \(t)" },
    roundWithGoal: { c, g in "Runde \(c) • Ziel \(g) Pkt." },
    roundGuesserLabel: "RATER DIESER RUNDE",
    suddenDeathBadge: "STECHEN",
    howRoundPlaysTitle: "So läuft diese Runde",
    howRoundPlaysBody: { c, g in
      "1. Gib das Handy reihum an die \(c) Erklärer weiter. Jeder deckt heimlich seine Karte auf und liest laut vor.\n2. Nur EINE Karte zeigt die echte Bedeutung!\n3. Danach wählt \(g), wem geglaubt wird."
    },
    passToPlayer: { n in "Weitergeben an \(n)" },
    explainerProgress: { c, t in "Erklärer \(c) von \(t)" },
    wordColon: { w in "Wort: \(w)" },
    eyesOnly: "NUR FÜR DICH",
    noPeekingHint: { g in "Achte darauf, dass \(g) und die anderen nicht spicken!" },
    tapCardToFlip: "Karte antippen zum Aufdecken",
    playerCardTitle: { n in "Karte von \(n)" },
    truthBadge: "WAHRHEIT • Nicht gewählt werden (-1)",
    bluffBadge: "BLUFF • Überzeuge den Rater (+2)",
    announceAloudHint: "Lies diese Definition jetzt laut vor und verdecke deine Karte vor dem Weitergeben!",
    hideAndHandToGuesser: { n in "Verdecken & an \(n) geben!" },
    hideAndPassNext: { n in "Verdecken & an \(n) weiter" },
    guesserTurnTitle: { n in "\(n) ist dran mit Raten!" },
    whichDefinitionReal: { w in "Welche Definition von „\(w)“ ist echt?" },
    lockInPick: { n in "\(n) auswählen!" },
    tapDefinitionAbove: "Tippe oben auf eine Definition",
    leaveMatchTitle: "Partie verlassen?",
    leaveMatchBody: "Aktuelle Punkte und Rundenfortschritt gehen verloren.",
    leave: "Verlassen",
    keepPlaying: "Weiterspielen",
    bullseyeBadge: "🎯 VOLTREFFER!",
    masterBluffBadge: "🎭 MEISTER-BLUFF!",
    spottedTruthHeadline: { g in "\(g) hat die Wahrheit erkannt!" },
    fooledGuesserHeadline: { b, g in "\(b) hat \(g) ausgetrickst!" },
    truthOutcomeSub: { g, r in "\(g) erhält +2 Pkt. • \(r) erhält -1 Pkt." },
    bluffOutcomeSub: { b, g in "\(b) erhält +2 Pkt. • \(g) erhält -1 Pkt." },
    realDefinitionOf: { w in "ECHTE BEDEUTUNG VON \(w.uppercased())" },
    heldByPlayer: { e, n in "Karte von \(e) \(n)" },
    allRoundCards: "Alle Karten dieser Runde",
    truthLabel: "WAHRHEIT",
    bluffLabel: "BLUFF",
    guessersPickTag: "• GEWÄHLT",
    scoreboardTitle: "Punktestand",
    liveScoreboardTitle: "Live-Punktestand",
    currentGuesserLabel: "Aktueller Rater",
    seeFinalWinner: "Sieger küren!",
    nextRound: "Nächste Runde",
    waitingHostNextRound: "Warte auf den Host für die nächste Runde...",
    championBadge: "FICTIONARY-CHAMPION",
    pointsAndRounds: { p, r in "\(p) Punkte • \(r) Runden" },
    masterBlufferAward: "MEISTER-BLUFFER",
    truthSeekerAward: "WAHRHEITSFINDER",
    fooledCount: { n in "\(n)x getäuscht" },
    spottedCount: { n in "\(n)x erkannt" },
    finalStandings: "Endstand",
    bluffsAndTruths: { b, t in "\(b) Bluffs • \(t) Treffer" },
    playAgain: "Nochmal spielen",
    backToHome: "Zurück zum Start",
    backToLobby: "Zurück zur Lobby",
    leaveRoom: "Raum verlassen",
    multiPhoneHeader: "Mehrere Handys (WLAN)",
    hostLobbyTitle: "Host-Lobby",
    joinedRoomTitle: "Raum beigetreten",
    yourNameLabel: "Dein Name (Avatar antippen)",
    hostARoom: "Raum erstellen",
    joinARoom: "Raum beitreten",
    localWifiHostTitle: "Lokales WLAN (iOS + Android)",
    localWifiHostHint: "Alle Handys im selben WLAN oder Hotspot verbinden. Funktioniert offline & zwischen iPhone und Android!",
    openRoomOnWifi: "Raum im WLAN öffnen",
    nearbyRooms: "Räume in der Nähe",
    scan: "Suchen",
    searchingWifi: "Suche Fictionary-Räume im WLAN...",
    noRoomsFound: "Noch keine Räume gefunden",
    noRoomsHint: "Der Host soll einen Raum öffnen, oder gib unten die IP:Port direkt ein.",
    directConnectTitle: "Direktverbindung (Hotspot / Manuell)",
    directConnectHint: "Gib die WLAN-Adresse vom Bildschirm des Hosts ein.",
    connectToHost: "Mit Host verbinden",
    join: "Beitreten",
    roomCodeLabel: "RAUMCODE",
    wifiAddressLabel: { ip, port in "WLAN-Adresse: \(ip):\(port)" },
    autoDiscoverableHint: "✅ Im selben WLAN automatisch sichtbar (Bonjour)",
    matchModeLabel: "Spielmodus",
    decksLabel: "Decks",
    playersInRoom: { c, m in "Spieler im Raum (\(c)/\(m))" },
    hostBadge: "HOST",
    youSuffix: " (Du)",
    startGame: "Spiel starten!",
    waitingMorePlayers: { n in "Warte auf \(n) weitere Spieler..." },
    waitingHostStart: "Warte darauf, dass der Host startet...",
    youAreGuesser: "🕵️ Du bist in dieser Runde der Rater!",
    youAreExplainer: "🎭 Du bist in dieser Runde Erklärer!",
    guesserWaitHint: "Hör genau zu, wenn alle ihre Definition vorlesen, und wähle die echte!",
    explainerWaitHint: "Du bekommst deine geheime Karte direkt aufs Display. Lies sie überzeugend vor!",
    dealCardsEveryone: "Karten an alle austeilen!",
    waitingHostDeal: "Warte, bis der Host Karten austeilt...",
    yourSecretCard: "Deine geheime Karte",
    hideCard: "Verdecken",
    showCard: "Zeigen",
    cardHidden: "Karte verdeckt",
    tapToFlipBack: "Tippen zum Aufdecken",
    announceToGuesserHint: { g in "Lies deine Definition laut vor, damit \(g) sie hört!" },
    announcedButton: "Ich habe vorgelesen!",
    announcedDoneBanner: { g in "✅ Bereit! Warte darauf, dass \(g) wählt..." },
    announcedStatus: "Vorgelesen",
    readingStatus: "Liest...",
    guesserAnnouncedProgress: { d, t in "\(d) von \(t) Erklärern fertig. Tippe auf die echte Definition!" },
    pickRealDefinition: "Echte Definition wählen",
    closeRoomConfirmTitle: "Raum für alle schließen?",
    leaveRoomConfirmTitle: "Raum verlassen?",
    closeRoomConfirmBody: "Alle verbundenen Spieler werden getrennt.",
    leaveRoomConfirmBody: "Du wirst vom Raum des Hosts getrennt.",
    closeRoom: "Raum schließen",
    stay: "Bleiben",
    joiningRoom: "Verbinde über WLAN...",
    connectionInterrupted: "Verbindung unterbrochen",
    backToMultiPhone: "Zurück zu Mehrere Handys",
    decksScreenTitle: "Wort-Decks & Editor",
    newCustomDeck: "Neues eigenes Deck",
    yourCustomDecks: "Deine eigenen Decks",
    downloadedPacksSection: "Heruntergeladene Pakete",
    builtInDecksSection: { w in "Eingebaute Decks (\(w) Wörter)" },
    customBadge: "EIGENES",
    packBadge: "PAKET",
    wordCountLabel: { n in "\(n) \(n == 1 ? "Wort" : "Wörter")" },
    spoilerShieldTitle: "Spoiler-Schutz aktiv",
    spoilerShieldBody: "Definitionen sind verborgen, damit künftige Runden spannend bleiben!",
    peekAtWords: { n in "Alle \(n) Wörter ansehen" },
    hideSpoilers: "Wieder verbergen",
    addWordCard: "Wortkarte hinzufügen",
    exportPack: "Paket exportieren",
    packStoreHeader: "Erweiterungspakete",
    allLanguagesChip: "Alle",
    importFromUrl: "URL-Import",
    importFromFile: "Datei-Import",
    catalogUrlSettings: "Katalog-Quelle",
    freeBadge: "GRATIS",
    downloadPack: "Laden",
    updatePack: "Update",
    installedBadge: "INSTALLIERT",
    uninstall: "Entfernen",
    unlockPremium: { p in "Freischalten (\(p))" },
    packInstalledMsg: { n in "'\(n)' installiert!" },
    rulesTitle: "So spielt man Fictionary",
    rulesStep1Title: "Ein seltenes Wort erscheint",
    rulesStep1Body: "Jede Runde ist ein Spieler der Rater und alle anderen sind Erklärer. Ein echtes, obskures Wort kommt auf den Tisch.",
    rulesStep2Title: "Jeder Erklärer erhält eine Karte",
    rulesStep2Body: "Nur EIN Erklärer bekommt die echte Wörterbuch-Definition. Alle anderen erhalten clevere Bluffs! Lest sie mit Pokerface laut vor.",
    rulesStep3Title: "Der Rater entscheidet",
    rulesStep3Body: "Nach allen Vorträgen tippt der Rater auf den Erklärer mit der vermeintlich echten Bedeutung.",
    scoringTwistTitle: "Der Punkte-Twist",
    ruleGuesserRight: "Rater wählt die ECHTE Karte:",
    ruleGuesserRightPts: "Rater +2 | Wahrheit -1",
    ruleGuesserWrong: "Rater fällt auf BLUFF rein:",
    ruleGuesserWrongPts: "Bluffer +2 | Rater -1",
    ruleProTip: "Tipp: Mit der WAHRHEIT lieber etwas verdächtig klingen, um kein -1 zu kassieren! Mit einem BLUFF voll überzeugen!",
    gotItLetsPlay: "Verstanden, los geht's!"
  )
}
