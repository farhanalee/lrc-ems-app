import SwiftUI

struct LoginView: View {
    @EnvironmentObject var app: AppState
    @EnvironmentObject var theme: ThemeStore
    @Environment(\.dismiss) private var dismiss

    @State private var username = ""
    @State private var password = ""
    @State private var loading = false
    @State private var error: String?

    var body: some View {
        ZStack {
            SceneBackground()
            ScrollView(showsIndicators: false) {
                VStack(spacing: 18) {
                    HStack {
                        Spacer()
                        CircleIconButton(icon: "xmark", tint: theme.p.ink) { dismiss() }
                    }
                    hero
                    form
                    VStack(spacing: 10) {
                        feature("magnifyingglass", "Vehicle and leave search work without login", Color(hex: 0x9CF2D2))
                        feature("calendar.badge.plus", "Apply leave after login", Color(hex: 0xFFD08A))
                        feature("shield.lefthalf.filled", "Staff sections by your permissions", Color(hex: 0xC9B6FF))
                    }
                    .padding(.top, 4)
                }
                .padding(16)
            }
            .scrollDismissesKeyboard(.interactively)
        }
        .preferredColorScheme(theme.dark ? .dark : .light)
    }

    private var hero: some View {
        VStack(spacing: 12) {
            Image("Logo").resizable().scaledToFit()
                .padding(10)
                .frame(width: 92, height: 92)
                .background(RoundedRectangle(cornerRadius: 28, style: .continuous).fill(Color.white))
            Text("Staff Login").font(.system(size: 30, weight: .black))
            Text("LRC (Private) Ltd. · Employee Management").font(.system(size: 13)).opacity(0.9)
        }
        .foregroundColor(.white)
        .frame(maxWidth: .infinity)
        .padding(.vertical, 28)
        .overlay(alignment: .topTrailing) { GlassOrb().frame(width: 50, height: 50).padding(12) }
        .lit(32, Brand.hero)
    }

    private var form: some View {
        VStack(spacing: 14) {
            GlassField(placeholder: "Username", text: $username, icon: "person.fill", capitalization: .never)
            GlassField(placeholder: "Password", text: $password, icon: "lock.fill", secure: true)
            if let e = error {
                Text(e).font(.system(size: 13, weight: .bold)).foregroundColor(theme.p.red)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            GradientButton(title: "Login", icon: "arrow.right.circle.fill", loading: loading,
                           enabled: !username.isEmpty && !password.isEmpty) {
                Task { await login() }
            }
        }
        .padding(18)
        .glass(28)
    }

    private func feature(_ icon: String, _ text: String, _ tone: Color) -> some View {
        HStack(spacing: 12) {
            Image(systemName: icon).font(.system(size: 15, weight: .bold)).foregroundColor(Color(hex: 0x0E1236))
                .frame(width: 34, height: 34)
                .background(RoundedRectangle(cornerRadius: 12).fill(tone))
            Text(text).font(.system(size: 13, weight: .semibold)).foregroundColor(theme.p.ink2)
            Spacer()
        }
    }

    private func login() async {
        loading = true
        error = nil
        defer { loading = false }
        do {
            let (token, user) = try await API.shared.login(username: username.trimmingCharacters(in: .whitespaces), password: password)
            app.signedIn(token: token, user: user)
        } catch {
            self.error = error.localizedDescription
        }
    }
}
