import Foundation
import Combine

/// Monetization / entitlements abstraction for iOS extension packs.
///
/// Swap `LocalPreviewBillingProvider` with a **StoreKit 2** (`Product.purchase()`)
/// implementation when publishing paid packs to the App Store — no UI or pack
/// download code needs to change.
@MainActor
public protocol PackBillingProvider: AnyObject {
  var ownedProductIds: Set<String> { get }
  func isOwned(_ productId: String) -> Bool
  func purchase(_ productId: String) async -> Result<Void, Error>
  func restorePurchases() async -> Result<Set<String>, Error>
}

@MainActor
public final class LocalPreviewBillingProvider: ObservableObject, PackBillingProvider {
  @Published public private(set) var ownedProductIds: Set<String> = []
  /// During TestFlight Beta, all extension packs are unlocked free without charging
  /// to stay compliant with Apple App Review Guideline 3.1.1 before StoreKit 2 products go live.
  public let isBetaPreviewMode: Bool

  private let entitlementsFile: URL

  public init(storageDir: URL? = nil, isBetaPreviewMode: Bool = true) {
    let dir = storageDir ?? (FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first
      ?? FileManager.default.temporaryDirectory).appendingPathComponent("Fictionary", isDirectory: true)
    try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    self.entitlementsFile = dir.appendingPathComponent("fictionary_entitlements.json")
    self.isBetaPreviewMode = isBetaPreviewMode
    self.ownedProductIds = loadOwned()
  }

  public func isOwned(_ productId: String) -> Bool {
    isBetaPreviewMode || ownedProductIds.contains(productId)
  }

  public func purchase(_ productId: String) async -> Result<Void, Error> {
    ownedProductIds.insert(productId)
    saveOwned()
    return .success(())
  }

  public func restorePurchases() async -> Result<Set<String>, Error> {
    ownedProductIds = loadOwned()
    return .success(ownedProductIds)
  }

  private func loadOwned() -> Set<String> {
    guard let data = try? Data(contentsOf: entitlementsFile),
          let list = try? JSONDecoder().decode([String].self, from: data) else {
      return []
    }
    return Set(list)
  }

  private func saveOwned() {
    if let data = try? JSONEncoder().encode(Array(ownedProductIds)) {
      try? data.write(to: entitlementsFile, options: .atomic)
    }
  }
}
