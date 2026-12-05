import SwiftUI
import CryptoKit
#if os(macOS)
import AppKit
#endif

// MARK: - Configuration

enum UpdateConfig {
    /// "owner/repository" on GitHub. After renaming the repository, update it here as well
    /// (GitHub keeps redirecting the old name, but the current name is more reliable).
    static let repository = "Madritsu/Rule34Swift"

    /// Which release asset belongs to this platform.
    #if os(macOS)
    static let assetSuffix = ".dmg"
    #else
    static let assetSuffix = ".ipa"
    #endif
}

// MARK: - Models

struct UpdateInfo: Equatable, Identifiable {
    var id: String { version }
    let version: String
    let notes: String
    let pageURL: URL
    let assetURL: URL
    let assetName: String
    let size: Int64
    /// SHA-256 reported by GitHub for the asset (optional).
    let sha256: String?
}

private struct GitHubRelease: Decodable {
    struct Asset: Decodable {
        let name: String
        let browserDownloadUrl: URL
        let size: Int64
        let digest: String?
    }
    let tagName: String
    let name: String?
    let body: String?
    let htmlUrl: URL
    let assets: [Asset]
}

enum UpdateError: LocalizedError {
    case noRelease
    case noAsset
    case badResponse(Int)
    case checksumMismatch
    case notWritable
    case installFailed(String)

    var errorDescription: String? {
        switch self {
        case .noRelease: return NSLocalizedString("No releases were found on GitHub.", comment: "")
        case .noAsset: return NSLocalizedString("The latest release has no file for this platform.", comment: "")
        case .badResponse(let code): return String(format: NSLocalizedString("GitHub answered with HTTP %ld.", comment: ""), code)
        case .checksumMismatch: return NSLocalizedString("The downloaded file is damaged (checksum mismatch). Try again.", comment: "")
        case .notWritable: return NSLocalizedString("Alcyone cannot replace itself in this location. Move it to the Applications folder and try again.", comment: "")
        case .installFailed(let detail): return String(format: NSLocalizedString("Installation failed: %@", comment: ""), detail)
        }
    }
}

// MARK: - Version comparison

enum AppVersion {
    /// "v1.2.3", "1.2.3-beta" → [1, 2, 3]
    static func components(_ raw: String) -> [Int] {
        var text = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        if text.lowercased().hasPrefix("v") { text.removeFirst() }
        let core = text.split(whereSeparator: { $0 == "-" || $0 == "+" || $0 == " " }).first.map(String.init) ?? text
        return core.split(separator: ".").map { Int($0) ?? 0 }
    }

    static func isNewer(_ candidate: String, than current: String) -> Bool {
        let a = components(candidate), b = components(current)
        for index in 0..<max(a.count, b.count) {
            let x = index < a.count ? a[index] : 0
            let y = index < b.count ? b[index] : 0
            if x != y { return x > y }
        }
        return false
    }

    static var current: String {
        Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "0"
    }
}

// MARK: - Manager

@MainActor
final class UpdateManager: ObservableObject {
    static let shared = UpdateManager()

    enum State: Equatable {
        case idle
        case checking
        case upToDate
        case available(UpdateInfo)
        case downloading(UpdateInfo, progress: Double)
        case installing(UpdateInfo)               // macOS: replacing the app and relaunching
        case readyToSave(UpdateInfo, fileURL: URL) // iOS: the IPA is downloaded, choose where to keep it
        case saved(UpdateInfo)
        case failed(String)
    }

    @Published private(set) var state: State = .idle
    @Published var isSheetPresented = false
    @Published var autoCheckEnabled: Bool {
        didSet { UserDefaults.standard.set(autoCheckEnabled, forKey: Keys.autoCheck) }
    }

    private enum Keys {
        static let autoCheck = "update.autoCheck"
        static let lastCheck = "update.lastCheck"
        static let skipped = "update.skippedVersion"
    }

    private var downloadTask: Task<Void, Never>?

    private init() {
        autoCheckEnabled = UserDefaults.standard.object(forKey: Keys.autoCheck) as? Bool ?? true
    }

    var isBusy: Bool {
        switch state {
        case .checking, .downloading, .installing: return true
        default: return false
        }
    }

    // MARK: Checking

    /// Called once per launch. Silent unless a newer version exists (and was not skipped).
    func checkOnLaunch() async {
        guard autoCheckEnabled else { return }
        let last = UserDefaults.standard.double(forKey: Keys.lastCheck)
        guard Date().timeIntervalSince1970 - last > 12 * 3600 else { return }
        await check(manual: false)
    }

    func check(manual: Bool) async {
        guard !isBusy else { if manual { isSheetPresented = true }; return }
        if manual { isSheetPresented = true }
        state = .checking
        do {
            let release = try await fetchLatestRelease()
            UserDefaults.standard.set(Date().timeIntervalSince1970, forKey: Keys.lastCheck)
            guard AppVersion.isNewer(release.tagName, than: AppVersion.current) else {
                state = .upToDate
                return
            }
            guard let asset = release.assets.first(where: { $0.name.lowercased().hasSuffix(UpdateConfig.assetSuffix) }) else {
                throw UpdateError.noAsset
            }
            var version = release.tagName.trimmingCharacters(in: .whitespaces)
            if version.lowercased().hasPrefix("v") { version.removeFirst() }
            let info = UpdateInfo(
                version: version,
                notes: release.body ?? "",
                pageURL: release.htmlUrl,
                assetURL: asset.browserDownloadUrl,
                assetName: asset.name,
                size: asset.size,
                sha256: asset.digest.flatMap { $0.hasPrefix("sha256:") ? String($0.dropFirst(7)) : nil }
            )
            state = .available(info)
            // Automatic checks do not nag about a version the user chose to skip.
            if !manual {
                if UserDefaults.standard.string(forKey: Keys.skipped) == version { return }
                isSheetPresented = true
            }
        } catch {
            if manual {
                state = .failed(error.localizedDescription)
            } else {
                state = .idle   // automatic check failed: stay silent
            }
        }
    }

    private func fetchLatestRelease() async throws -> GitHubRelease {
        let url = URL(string: "https://api.github.com/repos/\(UpdateConfig.repository)/releases/latest")!
        var request = URLRequest(url: url, timeoutInterval: 20)
        request.setValue("application/vnd.github+json", forHTTPHeaderField: "Accept")
        request.setValue("Alcyone-Updater", forHTTPHeaderField: "User-Agent")
        let (data, response) = try await URLSession.shared.data(for: request)
        let code = (response as? HTTPURLResponse)?.statusCode ?? 0
        if code == 404 { throw UpdateError.noRelease }
        guard (200..<300).contains(code) else { throw UpdateError.badResponse(code) }
        let decoder = JSONDecoder()
        decoder.keyDecodingStrategy = .convertFromSnakeCase
        return try decoder.decode(GitHubRelease.self, from: data)
    }

    // MARK: Actions

    func skip(_ info: UpdateInfo) {
        UserDefaults.standard.set(info.version, forKey: Keys.skipped)
        isSheetPresented = false
    }

    func dismiss() {
        isSheetPresented = false
        if case .available = state {} else if !isBusy { state = .idle }
    }

    func startDownload(_ info: UpdateInfo) {
        guard downloadTask == nil else { return }
        state = .downloading(info, progress: 0)
        downloadTask = Task { [weak self] in
            await self?.performDownload(info)
            self?.downloadTask = nil
        }
    }

    private func performDownload(_ info: UpdateInfo) async {
        do {
            let downloader = FileDownloader()
            let file = try await downloader.download(info.assetURL, suggestedName: info.assetName) { [weak self] value in
                Task { @MainActor in self?.state = .downloading(info, progress: value) }
            }
            if let expected = info.sha256 {
                let actual = try await Task.detached { try Self.sha256(of: file) }.value
                guard actual.lowercased() == expected.lowercased() else {
                    try? FileManager.default.removeItem(at: file)
                    throw UpdateError.checksumMismatch
                }
            }
            #if os(macOS)
            state = .installing(info)
            try await Task.detached { try MacInstaller.installAndRelaunch(from: file) }.value
            #else
            state = .readyToSave(info, fileURL: file)
            #endif
        } catch is CancellationError {
            state = .available(info)
        } catch {
            state = .failed(error.localizedDescription)
        }
    }

    func markSaved(_ info: UpdateInfo) { state = .saved(info) }
    func reopenAvailable(_ info: UpdateInfo) { state = .available(info) }

    nonisolated private static func sha256(of url: URL) throws -> String {
        let handle = try FileHandle(forReadingFrom: url)
        defer { try? handle.close() }
        var hasher = SHA256()
        while let chunk = try handle.read(upToCount: 1 << 20), !chunk.isEmpty { hasher.update(data: chunk) }
        return hasher.finalize().map { String(format: "%02x", $0) }.joined()
    }
}

// MARK: - Downloader with progress

private final class FileDownloader: NSObject, URLSessionDownloadDelegate, @unchecked Sendable {
    private var continuation: CheckedContinuation<URL, Error>?
    private var progress: (Double) -> Void = { _ in }
    private var session: URLSession?
    private var destination: URL?

    func download(_ url: URL, suggestedName: String, progress: @escaping (Double) -> Void) async throws -> URL {
        self.progress = progress
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent("AlcyoneUpdate-\(UUID().uuidString)")
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        destination = folder.appendingPathComponent(suggestedName)
        return try await withCheckedThrowingContinuation { continuation in
            self.continuation = continuation
            let session = URLSession(configuration: .default, delegate: self, delegateQueue: nil)
            self.session = session
            session.downloadTask(with: url).resume()
        }
    }

    func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didWriteData bytesWritten: Int64,
                    totalBytesWritten: Int64, totalBytesExpectedToWrite: Int64) {
        guard totalBytesExpectedToWrite > 0 else { return }
        progress(min(1, Double(totalBytesWritten) / Double(totalBytesExpectedToWrite)))
    }

    func urlSession(_ session: URLSession, downloadTask: URLSessionDownloadTask, didFinishDownloadingTo location: URL) {
        // The temporary file disappears after this method returns, so move it right away.
        guard let destination else { return finish(.failure(UpdateError.badResponse(0))) }
        if let http = downloadTask.response as? HTTPURLResponse, !(200..<300).contains(http.statusCode) {
            return finish(.failure(UpdateError.badResponse(http.statusCode)))
        }
        do {
            try? FileManager.default.removeItem(at: destination)
            try FileManager.default.moveItem(at: location, to: destination)
            finish(.success(destination))
        } catch {
            finish(.failure(error))
        }
    }

    func urlSession(_ session: URLSession, task: URLSessionTask, didCompleteWithError error: Error?) {
        if let error { finish(.failure(error)) }
    }

    private func finish(_ result: Result<URL, Error>) {
        guard let continuation else { return }
        self.continuation = nil
        session?.finishTasksAndInvalidate()
        continuation.resume(with: result)
    }
}

// MARK: - macOS installer

#if os(macOS)
enum MacInstaller {
    /// Mounts the DMG, copies the new app next to the current one, then lets a small helper script
    /// swap the bundles after this process quits and relaunch the app.
    static func installAndRelaunch(from dmg: URL) throws {
        let fm = FileManager.default
        let appURL = Bundle.main.bundleURL
        let parent = appURL.deletingLastPathComponent()
        guard fm.isWritableFile(atPath: parent.path), !appURL.path.hasPrefix("/Volumes/"), !appURL.path.contains("/AppTranslocation/") else {
            throw UpdateError.notWritable
        }

        let mountPoint = fm.temporaryDirectory.appendingPathComponent("AlcyoneMount-\(UUID().uuidString)")
        try fm.createDirectory(at: mountPoint, withIntermediateDirectories: true)
        _ = try run("/usr/bin/hdiutil", ["attach", "-nobrowse", "-readonly", "-noverify", "-noautoopen", "-mountpoint", mountPoint.path, dmg.path])
        defer {
            _ = try? run("/usr/bin/hdiutil", ["detach", "-force", mountPoint.path])
            try? fm.removeItem(at: mountPoint)
        }

        let contents = try fm.contentsOfDirectory(at: mountPoint, includingPropertiesForKeys: nil)
        guard let newApp = contents.first(where: { $0.pathExtension == "app" }) else {
            throw UpdateError.installFailed("Alcyone.app was not found inside the disk image.")
        }

        // Stage next to the destination so the final swap is an atomic rename on the same volume.
        let staging = parent.appendingPathComponent(".Alcyone-update.app")
        try? fm.removeItem(at: staging)
        _ = try run("/usr/bin/ditto", [newApp.path, staging.path])
        _ = try? run("/usr/bin/xattr", ["-cr", staging.path])

        let script = """
        #!/bin/sh
        PID=\(ProcessInfo.processInfo.processIdentifier)
        APP="\(appURL.path)"
        NEW="\(staging.path)"
        OLD="$APP.old"
        while kill -0 "$PID" 2>/dev/null; do sleep 0.3; done
        rm -rf "$OLD"
        if mv "$APP" "$OLD"; then
          if mv "$NEW" "$APP"; then
            rm -rf "$OLD"
          else
            mv "$OLD" "$APP"
          fi
        fi
        rm -rf "$NEW"
        /usr/bin/xattr -cr "$APP" 2>/dev/null
        /usr/bin/open "$APP"
        rm -f "$0"
        """
        let scriptURL = fm.temporaryDirectory.appendingPathComponent("alcyone-update-\(UUID().uuidString).sh")
        try script.write(to: scriptURL, atomically: true, encoding: .utf8)
        try fm.setAttributes([.posixPermissions: 0o755], ofItemAtPath: scriptURL.path)

        let helper = Process()
        helper.executableURL = URL(fileURLWithPath: "/bin/sh")
        helper.arguments = ["-c", "nohup /bin/sh '\(scriptURL.path)' >/dev/null 2>&1 &"]
        try helper.run()
        helper.waitUntilExit()

        DispatchQueue.main.async { NSApp.terminate(nil) }
    }

    @discardableResult
    private static func run(_ path: String, _ arguments: [String]) throws -> String {
        let process = Process()
        process.executableURL = URL(fileURLWithPath: path)
        process.arguments = arguments
        let output = Pipe()
        process.standardOutput = output
        process.standardError = output
        try process.run()
        let data = output.fileHandleForReading.readDataToEndOfFile()
        process.waitUntilExit()
        let text = String(data: data, encoding: .utf8) ?? ""
        guard process.terminationStatus == 0 else { throw UpdateError.installFailed(text.trimmingCharacters(in: .whitespacesAndNewlines)) }
        return text
    }
}
#endif

// MARK: - Views

/// Update sheet: shows the current step (checking, available, downloading, ...).
struct UpdateSheet: View {
    @ObservedObject var manager: UpdateManager
    #if !os(macOS)
    @State private var showsMover = false
    #endif

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            content
        }
        .padding(24)
        #if os(macOS)
        .frame(width: 440)
        #else
        .presentationDetents([.medium, .large])
        #endif
        .interactiveDismissDisabled(manager.isBusy)
        #if !os(macOS)
        .fileMover(isPresented: $showsMover, file: movableFile) { result in
            if case .success = result, case .readyToSave(let info, _) = manager.state { manager.markSaved(info) }
        }
        .onChange(of: manager.state) { newValue in
            if case .readyToSave = newValue { showsMover = true }
        }
        #endif
    }

    #if !os(macOS)
    private var movableFile: URL? {
        if case .readyToSave(_, let url) = manager.state { return url }
        return nil
    }
    #endif

    @ViewBuilder private var content: some View {
        switch manager.state {
        case .idle, .checking:
            HStack(spacing: 12) { ProgressView(); Text("Checking for updates…") }
            closeButton

        case .upToDate:
            Label("You're up to date", systemImage: "checkmark.circle.fill").font(.headline)
            Text("Alcyone \(AppVersion.current) is the latest version.").foregroundStyle(.secondary)
            closeButton

        case .available(let info):
            Text("Alcyone \(info.version) is available").font(.title3.bold())
            Text("You have \(AppVersion.current). Size: \(ByteCountFormatter.string(fromByteCount: info.size, countStyle: .file))")
                .font(.footnote).foregroundStyle(.secondary)
            if !info.notes.isEmpty {
                ScrollView { Text(notesText(info.notes)).frame(maxWidth: .infinity, alignment: .leading) }
                    .frame(maxHeight: 180)
            }
            #if os(macOS)
            Text("The app will download the update, replace itself and restart.").font(.footnote).foregroundStyle(.secondary)
            #else
            Text("iOS cannot install apps by itself: the IPA will be saved to a folder you choose (for example Downloads) and installed with your sideloading tool.")
                .font(.footnote).foregroundStyle(.secondary)
            #endif
            HStack {
                Button("Skip this version") { manager.skip(info) }
                Spacer()
                Button("Later") { manager.dismiss() }
                #if os(macOS)
                Button("Install and restart") { manager.startDownload(info) }.keyboardShortcut(.defaultAction)
                #else
                Button("Download") { manager.startDownload(info) }.buttonStyle(.borderedProminent)
                #endif
            }

        case .downloading(let info, let progress):
            Text("Downloading Alcyone \(info.version)…").font(.headline)
            ProgressView(value: progress)
            Text("\(Int(progress * 100))%").font(.footnote).foregroundStyle(.secondary)

        case .installing:
            HStack(spacing: 12) { ProgressView(); Text("Installing the update. Alcyone will restart…") }

        case .readyToSave(let info, _):
            Text("Alcyone \(info.version) is downloaded").font(.headline)
            Text("Choose where to save the IPA file.").foregroundStyle(.secondary)
            #if !os(macOS)
            Button("Save…") { showsMover = true }.buttonStyle(.borderedProminent)
            #endif

        case .saved(let info):
            Label("Saved", systemImage: "checkmark.circle.fill").font(.headline)
            Text("Alcyone \(info.version) is saved. Install it with your sideloading tool.").foregroundStyle(.secondary)
            closeButton

        case .failed(let message):
            Label("Update failed", systemImage: "exclamationmark.triangle.fill").font(.headline)
            Text(message).foregroundStyle(.secondary)
            HStack {
                Link("Open releases page", destination: URL(string: "https://github.com/\(UpdateConfig.repository)/releases")!)
                Spacer()
                Button("Close") { manager.dismiss() }
            }
        }
    }

    private var closeButton: some View {
        HStack { Spacer(); Button("Close") { manager.dismiss() } }
    }

    private func notesText(_ markdown: String) -> AttributedString {
        let options = AttributedString.MarkdownParsingOptions(interpretedSyntax: .inlineOnlyPreservingWhitespace)
        return (try? AttributedString(markdown: markdown, options: options)) ?? AttributedString(markdown)
    }
}

/// Settings row: version, check button, automatic checks toggle.
struct UpdateControls: View {
    @ObservedObject var manager: UpdateManager = .shared

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                Text("Version")
                Spacer()
                Text(AppVersion.current).foregroundStyle(.secondary)
            }
            Toggle("Check for updates automatically", isOn: $manager.autoCheckEnabled)
            Button {
                Task { await manager.check(manual: true) }
            } label: {
                if manager.isBusy {
                    HStack { ProgressView().controlSize(.small); Text("Checking for updates…") }
                } else {
                    Label("Check for updates", systemImage: "arrow.triangle.2.circlepath")
                }
            }
            .disabled(manager.isBusy)
        }
    }
}

extension View {
    /// Presents the update sheet and runs the quiet check at launch.
    func updatePrompts() -> some View {
        modifier(UpdatePromptModifier())
    }
}

private struct UpdatePromptModifier: ViewModifier {
    @ObservedObject private var manager = UpdateManager.shared

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $manager.isSheetPresented) { UpdateSheet(manager: manager) }
            .task { await manager.checkOnLaunch() }
    }
}
