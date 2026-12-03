import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Values come from iosApp/Configuration/Secrets.xcconfig via Info.plist.
        let url = Bundle.main.object(forInfoDictionaryKey: "SUPABASE_URL") as? String ?? ""
        let key = Bundle.main.object(forInfoDictionaryKey: "SUPABASE_ANON_KEY") as? String ?? ""
        _ = KoinIosKt.doInitKoinIos(supabaseUrl: url, supabaseAnonKey: key)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
