import Foundation

/// Small helper around JSONSerialization dictionaries (tolerant of numbers sent as strings and nulls).
struct J {
    let raw: [String: Any]

    init(_ raw: [String: Any]) { self.raw = raw }

    func str(_ k: String) -> String {
        if let s = raw[k] as? String { return s }
        if let n = raw[k] as? NSNumber { return n.stringValue }
        return ""
    }

    func int(_ k: String) -> Int {
        if let n = raw[k] as? NSNumber { return n.intValue }
        if let s = raw[k] as? String { return Int(s) ?? Int(Double(s) ?? 0) }
        return 0
    }

    func bool(_ k: String) -> Bool {
        if let n = raw[k] as? NSNumber { return n.boolValue }
        if let s = raw[k] as? String { return ["1", "true", "yes", "on"].contains(s.lowercased()) }
        return false
    }

    func obj(_ k: String) -> J? {
        guard let o = raw[k] as? [String: Any] else { return nil }
        return J(o)
    }

    func arr(_ k: String) -> [J] {
        guard let a = raw[k] as? [Any] else { return [] }
        return a.compactMap { item in
            guard let o = item as? [String: Any] else { return nil }
            return J(o)
        }
    }

    func strings(_ k: String) -> [String] {
        guard let a = raw[k] as? [Any] else { return [] }
        return a.compactMap { $0 as? String }
    }

    func isNull(_ k: String) -> Bool { raw[k] == nil || raw[k] is NSNull }
}

struct APIError: LocalizedError {
    let message: String
    let code: Int
    var errorDescription: String? { message }
}

/// Portal API - same endpoints as the Android app.
final class API {
    static let shared = API()
    static let base = "https://ems.lrcpk.com/"

    /// Called when the server says the saved login is no longer valid.
    var onUnauthorized: (() -> Void)?

    var token: String? {
        get { UserDefaults.standard.string(forKey: "ems_token") }
        set { UserDefaults.standard.set(newValue, forKey: "ems_token") }
    }

    private let session: URLSession = {
        let c = URLSessionConfiguration.default
        c.timeoutIntervalForRequest = 30
        c.requestCachePolicy = .reloadIgnoringLocalCacheData
        return URLSession(configuration: c)
    }()

    private static func encode(_ s: String) -> String {
        var allowed = CharacterSet.alphanumerics
        allowed.insert(charactersIn: "-._~")
        return s.addingPercentEncoding(withAllowedCharacters: allowed) ?? s
    }

    /// GET when `form` is nil, otherwise POST (form-encoded).
    func call(_ path: String, query: [String: String] = [:], form: [String: String]? = nil) async throws -> J {
        var urlString = API.base + path
        if !query.isEmpty {
            let q = query.map { "\(API.encode($0.key))=\(API.encode($0.value))" }.joined(separator: "&")
            urlString += "?" + q
        }
        guard let url = URL(string: urlString) else { throw APIError(message: "Bad address", code: 0) }
        var req = URLRequest(url: url)
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        if let t = token, !t.isEmpty { req.setValue(t, forHTTPHeaderField: "X-Auth-Token") }
        if let form = form {
            req.httpMethod = "POST"
            req.setValue("application/x-www-form-urlencoded; charset=utf-8", forHTTPHeaderField: "Content-Type")
            let body = form.map { "\(API.encode($0.key))=\(API.encode($0.value))" }.joined(separator: "&")
            req.httpBody = body.data(using: .utf8)
        }

        let result: (Data, URLResponse)
        do {
            result = try await session.data(for: req)
        } catch {
            throw APIError(message: "No internet connection. Please check and try again.", code: 0)
        }
        let data = result.0
        let response = result.1
        let code = (response as? HTTPURLResponse)?.statusCode ?? 0
        guard let obj = (try? JSONSerialization.jsonObject(with: data)) as? [String: Any] else {
            throw APIError(message: "Server error (\(code)). Please try again.", code: code)
        }
        let json = J(obj)
        if code == 401, token != nil, !path.hasSuffix("login.php") {
            DispatchQueue.main.async { self.onUnauthorized?() }
        }
        if !json.bool("ok") {
            let msg = json.str("error")
            throw APIError(message: msg.isEmpty ? "Something went wrong. Please try again." : msg, code: code)
        }
        return json
    }

    // MARK: auth

    func login(username: String, password: String) async throws -> (String, User) {
        let j = try await call("api/login.php", form: ["username": username, "password": password, "device": "iPhone app"])
        guard let u = j.obj("user") else { throw APIError(message: "Login failed", code: 0) }
        return (j.str("token"), User(u))
    }

    func logout() async {
        _ = try? await call("api/logout.php")
    }

    func me() async throws -> User {
        let j = try await call("api/me.php")
        guard let u = j.obj("user") else { throw APIError(message: "Login required", code: 401) }
        return User(u)
    }

    func home() async throws -> HomeInfo {
        let j = try await call("api/home.php")
        return HomeInfo(j)
    }

    // MARK: public

    func banners(_ placement: String = "home") async throws -> (Int, [Banner]) {
        let j = try await call("api/banners.php", query: ["placement": placement])
        let list = j.arr("banners").map { Banner($0) }.filter { !$0.image.isEmpty }
        return (min(15, max(3, j.int("interval") == 0 ? 4 : j.int("interval"))), list)
    }

    func recentLeaves(limit: Int = 5) async throws -> [RecentLeave] {
        try await call("api/leaves_recent.php", query: ["limit": String(limit)]).arr("leaves").map { RecentLeave($0) }
    }

    /// Employee photos by name (staff with the Employees permission) - used when a leave has no photo.
    func employeePhotos(_ q: String) async throws -> [(name: String, photo: String)] {
        try await call("api/employees.php", query: ["action": "list", "q": q, "status": "all"]).arr("employees").map { ($0.str("name"), $0.str("photo")) }
    }

    func searchVehicles(_ q: String) async throws -> VehicleSearchResult {
        let j = try await call("api/vehicles.php", query: ["action": "search", "q": q])
        return VehicleSearchResult(vehicles: j.arr("vehicles").map { Vehicle($0) }, passes: j.arr("passes").map { ResidentPass($0) })
    }

    func searchLeaves(_ q: String, fresh: Bool = false) async throws -> LeaveSearchResult {
        var query = ["q": q]
        if fresh { query["fresh"] = "1" }
        let j = try await call("api/leave_search.php", query: query)
        return LeaveSearchResult(profile: j.obj("profile").map { LeaveProfile($0) }, leaves: j.arr("leaves").map { LeaveRecord($0) })
    }

    // MARK: leave form

    func employeeSuggestions(_ q: String) async throws -> [EmployeeSuggestion] {
        try await call("api/employees.php", query: ["q": q]).arr("employees").map { EmployeeSuggestion($0) }
    }

    /// Name suggestions with a photo (if the portal sends one there).
    func employeeSuggestionPhotos(_ q: String) async throws -> [(name: String, photo: String)] {
        try await call("api/employees.php", query: ["q": q]).arr("employees").map { ($0.str("name"), $0.photoUrl()) }
    }

    func leaveTypes() async -> [String] {
        let list = (try? await call("api/leave_submit.php").strings("leave_types")) ?? []
        return list.isEmpty ? defaultLeaveTypes : list
    }

    func submitLeave(empName: String, designation: String, department: String, from: String, to: String,
                     reason: String, lateComer: Bool) async throws -> String {
        let j = try await call("api/leave_submit.php", form: [
            "empName": empName, "designation": designation, "department": department,
            "fromDate": from, "toDate": to, "leaveReason": reason, "lateComer": lateComer ? "true" : "false",
        ])
        let m = j.str("message")
        return m.isEmpty ? "Leave saved successfully" : m
    }

    // MARK: notifications feed

    func notifyFeed() async throws -> NotifyFeed {
        let j = try await call("api/notify.php")
        let vehicles: [FeedVehicle]? = j.isNull("vehicles") ? nil : j.arr("vehicles").map { FeedVehicle($0) }
        return NotifyFeed(leaves: j.arr("leaves").map { FeedLeave($0) }, vehicles: vehicles, messages: j.arr("messages").map { FeedMessage($0) })
    }
}

/// Job openings from the careers portal (public, read only).
enum Careers {
    static let base = "https://careers.lrcpk.com/"
    /// Last full list (Home shows the hiring strip from it at once).
    @MainActor static var cached: JobList?

    private static func get(_ query: [String: String]) async throws -> J {
        var comps = URLComponents(string: base + "api/jobs.php")!
        if !query.isEmpty { comps.queryItems = query.map { URLQueryItem(name: $0.key, value: $0.value) } }
        guard let url = comps.url else { throw APIError(message: "Bad address", code: 0) }
        var req = URLRequest(url: url)
        req.setValue("application/json", forHTTPHeaderField: "Accept")
        req.cachePolicy = .reloadIgnoringLocalCacheData
        let result: (Data, URLResponse)
        do { result = try await URLSession.shared.data(for: req) } catch {
            throw APIError(message: "No internet connection. Please check and try again.", code: 0)
        }
        let code = (result.1 as? HTTPURLResponse)?.statusCode ?? 0
        guard let obj = (try? JSONSerialization.jsonObject(with: result.0)) as? [String: Any] else {
            throw APIError(message: "Careers server error (\(code)). Please try again.", code: code)
        }
        let j = J(obj)
        if !j.bool("ok") {
            let m = j.str("error")
            throw APIError(message: m.isEmpty ? "Could not load jobs." : m, code: code)
        }
        return j
    }

    @MainActor
    static func jobs(_ q: String = "") async throws -> JobList {
        let t = q.trimmingCharacters(in: .whitespaces)
        let j = try await get(t.isEmpty ? [:] : ["q": t])
        let b = j.obj("brand")
        // closed jobs or jobs whose last date has passed are never shown
        let open = j.arr("jobs").map { Job($0) }.filter { $0.open && ($0.daysLeft ?? 0) >= 0 }
        let list = JobList(heroTitle: b?.str("hero_title") ?? "", heroText: b?.str("hero_text") ?? "",
                           seats: open.reduce(0) { $0 + $1.positions }, jobs: open)
        if t.isEmpty { cached = list }
        return list
    }

    static func job(_ id: Int) async throws -> Job {
        let j = try await get(["id": String(id)])
        guard let o = j.obj("job") else { throw APIError(message: "This job is no longer available.", code: 404) }
        return Job(o)
    }
}

let defaultLeaveTypes = ["Casual Leave", "Sick Leave", "Annual Leave", "Emergency Leave", "Half Day Leave", "others"]
