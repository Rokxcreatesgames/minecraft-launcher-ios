import SwiftUI

private enum LauncherStyle {
    static let background = Color(red: 0.12, green: 0.13, blue: 0.12)
    static let panel = Color(red: 0.19, green: 0.20, blue: 0.18)
    static let green = Color(red: 0.31, green: 0.62, blue: 0.22)
    static let darkGreen = Color(red: 0.20, green: 0.40, blue: 0.15)
    static let text = Color(red: 0.94, green: 0.92, blue: 0.84)
    static let muted = Color(red: 0.65, green: 0.66, blue: 0.62)
}

struct ContentView: View {
    @State private var selectedTab = 0

    var body: some View {
        TabView(selection: $selectedTab) {
            HomeView()
                .tabItem {
                    Label("Home", systemImage: "house.fill")
                }
                .tag(0)

            InstallationsView()
                .tabItem {
                    Label("Versions", systemImage: "square.stack.3d.up.fill")
                }
                .tag(1)

            ModsView()
                .tabItem {
                    Label("Mods", systemImage: "puzzlepiece.extension.fill")
                }
                .tag(2)

            SettingsView()
                .tabItem {
                    Label("Settings", systemImage: "gearshape.fill")
                }
                .tag(3)
        }
        .tint(LauncherStyle.green)
        .preferredColorScheme(.dark)
    }
}

struct HomeView: View {
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    VStack(spacing: 5) {
                        Text("MINECRAFT")
                            .font(.system(size: 36, weight: .black, design: .monospaced))
                            .tracking(-2)
                            .foregroundStyle(LauncherStyle.text)

                        Text("JAVA EDITION")
                            .font(.system(size: 13, weight: .bold, design: .monospaced))
                            .tracking(5)
                            .foregroundStyle(LauncherStyle.green)

                        Text("minecraft Launcher")
                            .font(.system(size: 12))
                            .foregroundStyle(LauncherStyle.muted)
                            .padding(.top, 5)
                    }
                    .padding(.top, 24)

                    VStack(alignment: .leading, spacing: 12) {
                        Text("CURRENT INSTALLATION")
                            .font(.system(size: 12, weight: .bold, design: .monospaced))
                            .foregroundStyle(LauncherStyle.muted)

                        HStack {
                            VStack(alignment: .leading, spacing: 5) {
                                Text("Minecraft 26.4.1")
                                    .font(.system(size: 20, weight: .bold))

                                Text("Latest selected version")
                                    .font(.system(size: 12))
                                    .foregroundStyle(LauncherStyle.muted)
                            }

                            Spacer()

                            Image(systemName: "cube.fill")
                                .font(.system(size: 34))
                                .foregroundStyle(LauncherStyle.green)
                        }
                    }
                    .padding(16)
                    .background(LauncherStyle.panel)
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                    VStack(spacing: 10) {
                        Button(action: {}) {
                            HStack {
                                Image(systemName: "play.fill")
                                Text("PLAY")
                                    .font(.system(size: 20, weight: .black, design: .monospaced))
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 17)
                            .background(Color.gray.opacity(0.35))
                            .foregroundStyle(LauncherStyle.muted)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                        .disabled(true)

                        Text("iOS JAVA RUNTIME NOT INSTALLED")
                            .font(.system(size: 10, weight: .bold, design: .monospaced))
                            .foregroundStyle(.orange)
                    }

                    VStack(alignment: .leading, spacing: 10) {
                        Label("ACCOUNT", systemImage: "person.crop.circle")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(LauncherStyle.muted)

                        Text("Not signed in")
                            .font(.system(size: 17, weight: .semibold))

                        Text("Microsoft authentication will be configured before online play is enabled.")
                            .font(.system(size: 12))
                            .foregroundStyle(LauncherStyle.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
                    .background(LauncherStyle.panel)
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                    VStack(spacing: 5) {
                        Text("INDEPENDENT LAUNCHER")
                            .font(.system(size: 10, weight: .bold, design: .monospaced))
                        Text("Uses official Minecraft Java Edition files.")
                            .font(.system(size: 11))
                            .foregroundStyle(LauncherStyle.muted)
                    }
                    .foregroundStyle(LauncherStyle.muted)
                    .padding(.bottom, 20)
                }
                .padding(.horizontal, 18)
            }
            .background(LauncherStyle.background.ignoresSafeArea())
            .toolbar(.hidden, for: .navigationBar)
        }
    }
}

struct InstallationsView: View {
    @State private var selectedVersion = "26.4.1"

    private let versions = ["26.4.1"]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    Text("INSTALLATIONS")
                        .font(.system(size: 25, weight: .black, design: .monospaced))

                    Text("Choose the Minecraft version for your profile.")
                        .font(.system(size: 13))
                        .foregroundStyle(LauncherStyle.muted)

                    ForEach(versions, id: \.self) { version in
                        Button {
                            selectedVersion = version
                        } label: {
                            HStack {
                                Image(systemName: "cube.fill")
                                    .font(.system(size: 26))
                                    .foregroundStyle(LauncherStyle.green)

                                VStack(alignment: .leading, spacing: 4) {
                                    Text("Minecraft \(version)")
                                        .font(.system(size: 16, weight: .bold))
                                    Text("Official release")
                                        .font(.system(size: 12))
                                        .foregroundStyle(LauncherStyle.muted)
                                }

                                Spacer()

                                if selectedVersion == version {
                                    Image(systemName: "checkmark.circle.fill")
                                        .foregroundStyle(LauncherStyle.green)
                                }
                            }
                            .padding(15)
                            .background(LauncherStyle.panel)
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                        .buttonStyle(.plain)
                    }

                    Text("The version files have been downloaded and verified on your PC. They still need to be transferred into the iOS app.")
                        .font(.system(size: 12))
                        .foregroundStyle(LauncherStyle.muted)
                        .padding(.top, 8)
                }
                .padding(18)
            }
            .background(LauncherStyle.background.ignoresSafeArea())
            .navigationTitle("Installations")
        }
    }
}

struct ModsView: View {
    @State private var selectedLoader = "Fabric"

    private let loaders = ["Fabric", "Forge", "NeoForge", "Vanilla"]

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    Text("MOD MANAGER")
                        .font(.system(size: 25, weight: .black, design: .monospaced))

                    Text("Mod loader")
                        .font(.system(size: 14, weight: .bold))

                    Picker("Mod loader", selection: $selectedLoader) {
                        ForEach(loaders, id: \.self) { loader in
                            Text(loader).tag(loader)
                        }
                    }
                    .pickerStyle(.segmented)

                    VStack(spacing: 12) {
                        Image(systemName: "puzzlepiece.extension")
                            .font(.system(size: 42))
                            .foregroundStyle(LauncherStyle.green)

                        Text("YOUR MODS")
                            .font(.system(size: 17, weight: .bold, design: .monospaced))

                        Text("No mods installed yet.")
                            .font(.system(size: 13))
                            .foregroundStyle(LauncherStyle.muted)

                        Text("Mod installation will become available when the iOS runtime and compatible mod-loader support are implemented.")
                            .font(.system(size: 12))
                            .foregroundStyle(LauncherStyle.muted)
                            .multilineTextAlignment(.center)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(25)
                    .background(LauncherStyle.panel)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                }
                .padding(18)
            }
            .background(LauncherStyle.background.ignoresSafeArea())
            .navigationTitle("Mods")
        }
    }
}

struct SettingsView: View {
    @State private var showFPS = true
    @State private var enableLogs = false
    @State private var javaTestResult = "Java runtime has not been tested."

    var body: some View {
        NavigationStack {
            Form {
                Section("GAME") {
                    Toggle("Show FPS", isOn: $showFPS)
                    Toggle("Enable launcher logs", isOn: $enableLogs)
                }

                Section("RUNTIME") {
                    LabeledContent("Required Java", value: "25")
                    LabeledContent("Runtime status", value: "OpenJDK integration test")
                    LabeledContent("Graphics backend", value: "Not configured")

                    Button {
                        javaTestResult = JavaRuntimeBridge.runHelloWorld()
                    } label: {
                        Label("TEST JAVA RUNTIME", systemImage: "terminal")
                    }

                    Text(javaTestResult)
                        .font(.system(size: 12, design: .monospaced))
                        .foregroundStyle(LauncherStyle.muted)
                        .textSelection(.enabled)
                }

                Section("ACCOUNT") {
                    LabeledContent("Microsoft account", value: "Not connected")
                }

                Section("ABOUT") {
                    LabeledContent("Application", value: "minecraft Launcher")
                    LabeledContent("Version", value: "0.1.0")
                    LabeledContent("Game", value: "Minecraft Java Edition")
                }
            }
            .scrollContentBackground(.hidden)
            .background(LauncherStyle.background)
            .navigationTitle("Settings")
        }
    }
}