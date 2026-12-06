import SwiftUI
import Shared

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var delegate

    init() {
        // Values come from iosApp/Configuration/Secrets.xcconfig via Info.plist.
        let url = Bundle.main.object(forInfoDictionaryKey: "SUPABASE_URL") as? String ?? ""
        let key = Bundle.main.object(forInfoDictionaryKey: "SUPABASE_ANON_KEY") as? String ?? ""
        let google = Bundle.main.object(forInfoDictionaryKey: "GOOGLE_WEB_CLIENT_ID") as? String ?? ""
        _ = KoinIosKt.doInitKoinIos(supabaseUrl: url, supabaseAnonKey: key, googleWebClientId: google)
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    AuthDeeplinkIosKt.handleAuthDeeplink(url: url)
                }
        }
    }
}
