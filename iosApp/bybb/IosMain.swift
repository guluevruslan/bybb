import BybbUi
import SwiftUI

@main
struct IosMain: App {
    init() {
        MainViewControllerKt.prepareApp(cipher: BackupCipher())
    }

    var body: some Scene {
        WindowGroup {
            // Compose handles the safe areas and the keyboard itself.
            ComposeScreen().ignoresSafeArea()
        }
    }
}

private struct ComposeScreen: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.mainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
