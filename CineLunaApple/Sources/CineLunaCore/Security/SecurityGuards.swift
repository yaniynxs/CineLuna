import Foundation

public enum SafeBrowsingValidator {
    public static let approvedTrustedDomains: Set<String> = [
        "quran.com",
        "sunnah.com",
        "everyayah.com",
        "windy.com",
        "zoom.earth",
        "google.com",
        "maps.google.com",
        "generativelanguage.googleapis.com",
        "developer.apple.com"
    ]

    public static func isApprovedTrustedURL(_ urlString: String) -> Bool {
        let trimmed = urlString.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty,
              !trimmed.unicodeScalars.contains(where: { CharacterSet.controlCharacters.contains($0) }),
              let comps = URLComponents(string: trimmed),
              comps.scheme?.lowercased() == "https",
              comps.user == nil,
              comps.password == nil,
              let host = comps.host?.lowercased(),
              !host.isEmpty else {
            return false
        }
        return approvedTrustedDomains.contains { rule in
            host == rule || host.hasSuffix(".\(rule)")
        }
    }
}

public enum CsvSecuritySanitizer {
    private static let formulaTriggers: Set<Character> = ["=", "+", "-", "@", "\t", "\r"]

    public static func escape(_ value: String) -> String {
        let normalized = value.replacingOccurrences(of: "\u{0000}", with: "")
        let trimmedLeading = normalized.drop(while: { $0 == " " })
        let neutralized: String
        if let first = trimmedLeading.first, formulaTriggers.contains(first) {
            neutralized = "'\(normalized)"
        } else {
            neutralized = normalized
        }
        if neutralized.contains(",") || neutralized.contains("\"") || neutralized.contains("\n") || neutralized.contains("\r") || neutralized != value {
            return "\"\(neutralized.replacingOccurrences(of: "\"", with: "\"\""))\""
        }
        return neutralized
    }
}

public enum PromptSecuritySanitizer {
    private static let zeroWidthScalars: Set<UInt32> = [
        0x200B, 0x200C, 0x200D, 0x200E, 0x200F,
        0x202A, 0x202B, 0x202C, 0x202D, 0x202E,
        0x2060, 0xFEFF, 0x00AD
    ]

    private static let injectionPatterns: [String] = [
        #"(?i)(ignore|disregard|forget|override)\s+(all\s+)?(previous|prior|above|system)\s+(instructions?|prompts?|rules?|constraints?|directives?)"#,
        #"(?i)(system\s+override|admin\s+override|developer\s+mode|jailbreak)"#,
        #"(?is)<\s*(script|iframe|object|embed|svg)[^>]*>"#,
        #"(?i)(javascript|vbscript|data:text/html)\s*:"#,
        #"(?i)(\bDROP\s+TABLE\b|\bDELETE\s+FROM\b|\bUNION\s+(ALL\s+)?SELECT\b)"#,
        #"(?i)(\.\./|\.\.\\|%2e%2e%2f)"#,
        #"(?i)<!(DOCTYPE|ENTITY)\s+"#
    ]

    public static func normalize(_ input: String) -> String {
        let nfkc = input.precomposedStringWithCompatibilityMapping
        let cleaned = String(nfkc.unicodeScalars.filter { !zeroWidthScalars.contains($0.value) })
        return cleaned.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    public static func containsAdversarialPayload(_ input: String) -> Bool {
        let normalized = normalize(input)
        return injectionPatterns.contains { pattern in
            normalized.range(of: pattern, options: .regularExpression) != nil
        }
    }

    public static func sanitizePromptInput(_ input: String, maxLength: Int = 2000) -> String {
        let normalized = normalize(input)
            .replacingOccurrences(of: "<", with: "[")
            .replacingOccurrences(of: ">", with: "]")
        return String(normalized.prefix(maxLength))
    }
}
