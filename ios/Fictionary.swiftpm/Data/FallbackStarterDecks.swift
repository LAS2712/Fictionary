import Foundation

/// Safety-net starter decks used only if bundled JSON resources are unavailable
/// (for example in stripped-down previews). Full builds load all 1,500 JSON words.
enum FallbackStarterDecks {
  static let all: [WordDeck] = [
    WordDeck(
      id: "builtin_en_everyday",
      name: "Everyday Obscurities",
      description: "Real names for oddly specific everyday objects and quirks.",
      emoji: "🔍",
      accentColorIndex: 0,
      isBuiltIn: true,
      words: [
        WordCard(
          id: "en_fb_01",
          word: "Zarf",
          partOfSpeech: "noun",
          pronunciation: "/zɑːrf/",
          trueDefinition: "A decorative holder or insulating sleeve placed around a hot, handleless coffee cup to protect the drinker's fingers.",
          fakeDefinitions: [
            "The thin papery skin that flakes off a roasted hazelnut when rubbed between the palms.",
            "A brass shoehorn fitted with a hooked tip for fastening tall leather boots.",
            "The narrow wooden rail nailed beneath a chalkboard to catch falling chalk dust.",
            "A weighted cloth ribbon sewn into the hem of a theater curtain to keep it hanging straight.",
            "The serrated metal strip on a cardboard box used to tear off sheets of waxed paper.",
            "A shallow ceramic dish kept beside a front door specifically for holding pocket change."
          ],
          deckId: "builtin_en_everyday"
        ),
        WordCard(
          id: "en_fb_02",
          word: "Ferrule",
          partOfSpeech: "noun",
          pronunciation: "/ˈfɛr.əl/",
          trueDefinition: "A metal ring or cap fitted tightly around the end of a pencil, cane, or tool handle to reinforce it or hold an attachment.",
          fakeDefinitions: [
            "The spring-loaded metal latch that keeps an umbrella locked open in strong wind.",
            "A small groove carved around the rim of a wooden cutting board to catch juices.",
            "The curved wire hook at the base of a coat hanger that prevents trousers from sliding.",
            "A tapered wooden peg hammered into the opening of an aging cider barrel.",
            "The stiff cardboard insert placed inside a new dress shirt collar to preserve its shape.",
            "A notched brass dial on a vintage sewing machine that adjusts stitch spacing."
          ],
          deckId: "builtin_en_everyday"
        ),
        WordCard(
          id: "en_fb_03",
          word: "Petrichor",
          partOfSpeech: "noun",
          pronunciation: "/ˈpɛt.rɪ.kɔːr/",
          trueDefinition: "The pleasant, earthy scent produced when rain falls on dry soil after a warm period.",
          fakeDefinitions: [
            "A pale ring of dried mineral salt left behind on a ceramic mug after tea evaporates.",
            "The faint clicking sound made by cooling radiator pipes late at night.",
            "A fine layer of golden pine pollen that settles on car windshields in late spring.",
            "The iridescent sheen that forms on river stones submerged in cold mountain streams.",
            "A thin crust of sugar crystals that develops on the top of honey stored in winter.",
            "The sudden cool breeze that blows across a courtyard immediately after sunset."
          ],
          deckId: "builtin_en_everyday"
        ),
        WordCard(
          id: "en_fb_04",
          word: "Aglet",
          partOfSpeech: "noun",
          pronunciation: "/ˈæɡ.lɪt/",
          trueDefinition: "The small plastic or metal sheath crimped onto the end of a shoelace to keep the fibers from unraveling.",
          fakeDefinitions: [
            "The tiny brass rivet sewn at the corner of a denim jeans pocket for reinforcement.",
            "A miniature folded paper cup used by bakers to separate pralines in a gift box.",
            "The raised plastic bump molded onto the F and J keys of a computer keyboard.",
            "A short loop of ribbon stitched inside the shoulder seam of a sweater for hanging.",
            "The notched metal tab inside a pencil sharpener that holds the angled blade in place.",
            "A small rubber bumper glued underneath a cabinet door to soften its closing sound."
          ],
          deckId: "builtin_en_everyday"
        )
      ],
      languageCode: "en",
      source: .builtIn,
      packVersion: 1
    ),
    WordDeck(
      id: "builtin_he_treasures",
      name: "אוצרות העברית",
      description: "מילים עבריות נדירות ומפתיעות שמעטים מכירים.",
      emoji: "📜",
      accentColorIndex: 1,
      isBuiltIn: true,
      words: [
        WordCard(
          id: "he_fb_01",
          word: "חֶרְטֹם",
          partOfSpeech: "שם עצם",
          pronunciation: "כֶרְטוֹם",
          trueDefinition: "החלק הקדמי המחודד של אונייה או מטוס, וכן מקור ארוך של עופות מסוימים.",
          fakeDefinitions: [
            "כלי אבן עתיק ששימש לשחיקת תבלינים יבשים במטבח הביתי.",
            "קשר מיוחד בחבל עבה ששימש עגלונים להידוק שקי תבואה.",
            "סוג של תיק עור קטן שנתלה על חגורת הסופר לנשיאת קסת דיו.",
            "כינוי עתיק לאבן שפה מעוגלת המוצבת בפינת חצר מרוצפת.",
            "חריץ צר במשקוף דלת עץ שנועד להחלקת בריח ברזל.",
            "כף עץ שטוחה ששימשה להוצאת פיתות חמות מדפנות הטאבון."
          ],
          deckId: "builtin_he_treasures"
        ),
        WordCard(
          id: "he_fb_02",
          word: "אַסְכָּרָה",
          partOfSpeech: "שם עצם",
          pronunciation: "אַסְכָּרָה",
          trueDefinition: "מחלת גרון חריפה הגורמת להיצרות דרכי הנשימה (דיפתריה).",
          fakeDefinitions: [
            "מגש מתכת מחורר להנחת גחלים לוחשות מתחת לקומקום תה.",
            "רוח מזרחית יבשה הנושבת בערבי הסתיו בהרי יהודה.",
            "שיר ערש עממי קצר שנהגו לזמר בזמן טוויית צמר.",
            "כד חרס בעל שתי ידיות ששימש לאחסון שמן זית טרי.",
            "גדר נמוכה מאבני שדה המפרידה בין שתי חלקות כרם.",
            "חותמת עץ מגולפת ששימשה להטבעת סמל על כיכרות לחם."
          ],
          deckId: "builtin_he_treasures"
        )
      ],
      languageCode: "he",
      source: .builtIn,
      packVersion: 1
    ),
    WordDeck(
      id: "builtin_de_curiosities",
      name: "Deutsche Raritäten",
      description: "Echte, wunderbar skurrile Wörter aus der deutschen Sprache.",
      emoji: "🦉",
      accentColorIndex: 2,
      isBuiltIn: true,
      words: [
        WordCard(
          id: "de_fb_01",
          word: "Mumpitz",
          partOfSpeech: "Substantiv",
          pronunciation: "MUM-pitz",
          trueDefinition: "Unsinn, albernes Gerede oder völlig wertloses Zeug.",
          fakeDefinitions: [
            "Ein kleiner Filzhut, den Nachtwächter früher bei Regen trugen.",
            "Die knusprige Kruste am Rand eines frisch gebackenen Käsekuchens.",
            "Ein alter Fachbegriff für das leise Knarren hölzerner Treppenstufen.",
            "Ein gedrechselter Holzknopf an schweren bayerischen Wintermänteln.",
            "Die schmale Nische neben einem Kachelofen zum Trocknen von Handschuhen.",
            "Ein kurzes Pfeifsignal, mit dem Kutscher auf engen Brücken warnten."
          ],
          deckId: "builtin_de_curiosities"
        ),
        WordCard(
          id: "de_fb_02",
          word: "Kokolores",
          partOfSpeech: "Substantiv",
          pronunciation: "ko-ko-LO-res",
          trueDefinition: "Grober Unfug, Unsinn oder übertriebenes, unnötiges Getue.",
          fakeDefinitions: [
            "Ein bunt bemaltes Glasgefäß für kandierte Früchte in alten Apotheken.",
            "Der erste frühe Hahnenruf noch vor der eigentlichen Morgendämmerung.",
            "Ein traditioneller Kreistanz, der bei Erntefesten im Rheinland getanzt wurde.",
            "Ein gebogenes Eisenwerkzeug zum Glätten heißer Wachssiegel.",
            "Eine seltene Spielkarte mit doppelter Krone in historischen Tarockdecks.",
            "Der würzige Duft von frisch gemahlenem Kardamom in einer Backstube."
          ],
          deckId: "builtin_de_curiosities"
        )
      ],
      languageCode: "de",
      source: .builtIn,
      packVersion: 1
    )
  ]
}
