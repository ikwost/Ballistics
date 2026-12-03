import BallisticSpecAppFeature
import BallisticSpecSharedBridge
import ComposableArchitecture
import SwiftUI

@main
struct BallisticSpecApp: App {
    private let container: SharedGraphContainer
    private let store: StoreOf<AppFeature>

    init() {
        let container = SharedGraphContainer.makeDefault()
        self.container = container
        self.store = Store(initialState: AppFeature.State()) {
            AppFeature()
        } withDependencies: { dependencies in
            dependencies.configureLive(with: container)
        }
    }

    var body: some Scene {
        WindowGroup {
            AppRootView(store: store)
                .onOpenURL { url in
                    store.send(.deepLinkReceived(url.absoluteString))
                }
        }
    }
}
