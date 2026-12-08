import Foundation

struct User: Equatable {
    let username: String
    let fullname: String
    let email: String
    let role: String
    let superAdmin: Bool
    let permissions: [String]

    init(_ j: J) {
        username = j.str("username")
        let full = j.str("fullname")
        fullname = full.isEmpty ? j.str("username") : full
        email = j.str("email")
        let r = j.str("role")
        role = r.isEmpty ? "User" : r
        superAdmin = j.bool("super")
        permissions = j.strings("permissions")
    }

    init(username: String, fullname: String, email: String, role: String, superAdmin: Bool, permissions: [String]) {
        self.username = username
        self.fullname = fullname
        self.email = email
        self.role = role
        self.superAdmin = superAdmin
        self.permissions = permissions
    }

    func can(_ p: String) -> Bool { superAdmin || permissions.contains(p) }

    var firstName: String {
        let f = fullname.trimmingCharacters(in: .whitespaces).split(separator: " ").first.map { String($0) } ?? ""
        return f.isEmpty ? username : f
    }

    var initials: String { initialsOf(fullname.isEmpty ? username : fullname) }

    /// Saved on the phone so the app opens signed in.
    var dictionary: [String: Any] {
        ["username": username, "fullname": fullname, "email": email, "role": role, "super": superAdmin, "permissions": permissions]
    }
}

func initialsOf(_ name: String) -> String {
    var out = ""
    for part in name.split(separator: " ").prefix(2) {
        if let c = part.first { out += String(c).uppercased() }
    }
    return out.isEmpty ? "?" : out
}

struct Banner: Identifiable, Equatable {
    let id: Int
    let title: String
    let subtitle: String
    let image: String
    let link: String

    init(_ j: J) {
        id = j.int("id")
        title = j.str("title")
        subtitle = j.str("subtitle")
        image = j.str("image")
        link = j.str("link")
    }
}

struct VehicleStats: Equatable {
    let total, exempted, discounted, pending, passes, scansToday: Int

    init(_ j: J) {
        total = j.int("total")
        exempted = j.int("exempted")
        discounted = j.int("discounted")
        pending = j.int("pending")
        passes = j.int("passes")
        scansToday = j.int("scans_today")
    }
}

struct HomeInfo: Equatable {
    let user: User?
    let stats: VehicleStats?
    let activeStaff: Int?
    let inactiveStaff: Int?

    init(_ j: J) {
        user = j.obj("user").map { User($0) }
        stats = j.obj("stats").map { VehicleStats($0) }
        let e = j.obj("employees")
        activeStaff = e?.int("active")
        inactiveStaff = e?.int("inactive")
    }
}

/// status: exempted | discounted | pending | unknown
struct Vehicle: Identifiable {
    let id: Int
    let vehicleNo: String
    let status: String
    let statusText: String
    let image: String?
    let referee: String
    let driver: String
    let mobile: String
    let createdAt: String
    let hasDetails: Bool

    init(_ j: J) {
        id = j.int("id")
        vehicleNo = j.str("vehicle_no")
        status = j.str("status")
        statusText = j.str("status_text")
        let img = j.str("image")
        image = img.isEmpty ? nil : img
        referee = j.str("referee_name")
        driver = j.str("driver_owner_name")
        mobile = j.str("mobile_no")
        createdAt = j.str("created_at")
        hasDetails = j.raw["referee_name"] != nil
    }
}

struct ResidentPass: Identifiable {
    let id: Int
    let vehicleNo: String
    let holderName: String
    let issueDate: String
    let issuer: String

    init(_ j: J) {
        id = j.int("id")
        vehicleNo = j.str("vehicle_no")
        holderName = j.str("holder_name")
        issueDate = j.str("issue_date")
        issuer = j.str("issuer_name")
    }
}

struct VehicleSearchResult {
    let vehicles: [Vehicle]
    let passes: [ResidentPass]
}

struct RecentLeave: Identifiable, Equatable {
    var id: String { name + "|" + from + "|" + to + "|" + reason }
    let name: String
    let designation: String
    let department: String
    let from: String
    let to: String
    let days: String
    let reason: String
    let state: String // upcoming | on_leave | over | unknown

    init(_ j: J) {
        name = j.str("name")
        designation = j.str("designation")
        department = j.str("department")
        from = j.str("from")
        to = j.str("to")
        days = j.str("days")
        reason = j.str("reason")
        state = j.str("state")
    }
}

struct LeaveProfile {
    let name: String
    let designation: String
    let department: String
    let totalLeaves: Int
    let totalDays: String
    let lastLeave: String
    let stale: Bool

    init(_ j: J) {
        name = j.str("name")
        designation = j.str("designation")
        department = j.str("department")
        totalLeaves = j.int("total_leaves")
        totalDays = j.str("total_days")
        lastLeave = j.str("last_leave")
        stale = j.bool("stale")
    }
}

struct LeaveRecord: Identifiable {
    let id = UUID()
    let name: String
    let from: String
    let to: String
    let days: String
    let reason: String
    let nextSchedule: String
    let lateComer: Bool

    init(_ j: J) {
        name = j.str("name")
        from = j.str("from")
        to = j.str("to")
        days = j.str("days")
        reason = j.str("reason")
        nextSchedule = j.str("next_schedule")
        lateComer = j.bool("late_comer")
    }
}

struct LeaveSearchResult {
    let profile: LeaveProfile?
    let leaves: [LeaveRecord]
}

struct EmployeeSuggestion: Identifiable {
    var id: String { name + designation }
    let name: String
    let designation: String
    let department: String

    init(_ j: J) {
        name = j.str("name")
        designation = j.str("designation")
        department = j.str("department")
    }
}

// MARK: notification feed (api/notify.php)

struct FeedLeave {
    let key, name, designation, from, to, reason: String

    init(_ j: J) {
        key = j.str("key")
        name = j.str("name")
        designation = j.str("designation")
        from = j.str("from")
        to = j.str("to")
        reason = j.str("reason")
    }
}

struct FeedVehicle {
    let id: Int
    let vehicleNo: String
    let statusText: String

    init(_ j: J) {
        id = j.int("id")
        vehicleNo = j.str("vehicle_no")
        statusText = j.str("status_text")
    }
}

struct FeedMessage {
    let id: Int
    let title: String
    let body: String
    let open: String
    let link: String

    init(_ j: J) {
        id = j.int("id")
        title = j.str("title")
        body = j.str("body")
        open = j.str("open")
        link = j.str("link")
    }
}

struct NotifyFeed {
    let leaves: [FeedLeave]
    let vehicles: [FeedVehicle]?
    let messages: [FeedMessage]
}

/// Display helpers shared by screens.
enum Fmt {
    /// "05 Dec → 07 Dec" style range (keeps the server text when it is not a date).
    static func range(_ from: String, _ to: String) -> String {
        let a = from.trimmingCharacters(in: .whitespaces)
        let b = to.trimmingCharacters(in: .whitespaces)
        if b.isEmpty || a == b { return a }
        if a.isEmpty { return b }
        return a + " → " + b
    }
}
