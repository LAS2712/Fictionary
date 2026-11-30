import SwiftUI

enum PartyTheme {
  static let electricViolet = Color(hex: 0x6C3BFF)
  static let electricVioletLight = Color(hex: 0xEEE8FF)
  static let electricVioletDark = Color(hex: 0x4B1FD6)

  static let coralPunch = Color(hex: 0xFF4D6D)
  static let coralPunchLight = Color(hex: 0xFFE5EA)

  static let sunnyAmber = Color(hex: 0xFFB703)
  static let sunnyAmberLight = Color(hex: 0xFFF4D1)
  static let sunnyAmberDark = Color(hex: 0x8A5B00)

  static let mintEmerald = Color(hex: 0x00B87C)
  static let mintEmeraldLight = Color(hex: 0xD8FAF0)
  static let mintEmeraldDark = Color(hex: 0x006B47)

  static let skyCyan = Color(hex: 0x00A8E8)
  static let warmCanvas = Color(hex: 0xFFF9F2)
  static let deepInk = Color(hex: 0x1A1433)
  static let mutedInk = Color(hex: 0x5D547A)

  static let palette: [Color] = [
    Color(hex: 0x6C3BFF),
    Color(hex: 0xFF4D6D),
    Color(hex: 0x00B87C),
    Color(hex: 0xFF8C00),
    Color(hex: 0x0096FF),
    Color(hex: 0xE040FB),
    Color(hex: 0xFFB703),
    Color(hex: 0x00BFA5),
  ]

  static let playerEmojis = [
    "🦊", "🐙", "🦉", "🦁", "🐸", "🦄", "🐧", "🐝", "🦖", "🐱", "🐶", "🦋",
  ]

  static let deckEmojis = [
    "🎲", "📚", "🧚", "🌿", "🔬", "🍳", "🏛️", "🎩", "🌍", "✨",
  ]

  static func partyColor(_ index: Int) -> Color {
    let count = palette.count
    return palette[((index % count) + count) % count]
  }
}

extension Color {
  init(hex: UInt32, alpha: Double = 1.0) {
    self.init(
      .sRGB,
      red: Double((hex >> 16) & 0xFF) / 255.0,
      green: Double((hex >> 8) & 0xFF) / 255.0,
      blue: Double(hex & 0xFF) / 255.0,
      opacity: alpha
    )
  }
}

extension View {
  /// Centers content in a comfortable tabletop column on iPad while staying full-width on iPhone.
  func ipadCenteredColumn(maxWidth: CGFloat = 680) -> some View {
    frame(maxWidth: maxWidth)
      .frame(maxWidth: .infinity)
  }
}
