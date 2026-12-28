import BybbUi
import CryptoKit
import Foundation

/// AES-256-GCM for backup files. CryptoKit can be called only from Swift.
final class BackupCipher: IosCipher {
    private static let tagSize = 16

    func seal(plain: Data, key: Data, nonce: Data, header: Data) -> Data? {
        guard let nonce = try? AES.GCM.Nonce(data: nonce),
              let box = try? AES.GCM.seal(
                  plain,
                  using: SymmetricKey(data: key),
                  nonce: nonce,
                  authenticating: header
              )
        else { return nil }
        return box.ciphertext + box.tag
    }

    func open(encrypted: Data, key: Data, nonce: Data, header: Data) -> Data? {
        guard encrypted.count >= Self.tagSize,
              let nonce = try? AES.GCM.Nonce(data: nonce),
              let box = try? AES.GCM.SealedBox(
                  nonce: nonce,
                  ciphertext: encrypted.dropLast(Self.tagSize),
                  tag: encrypted.suffix(Self.tagSize)
              )
        else { return nil }
        return try? AES.GCM.open(box, using: SymmetricKey(data: key), authenticating: header)
    }
}
