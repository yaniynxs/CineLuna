import Foundation
import SwiftData

@Model
public final class SightingLogRecord {
    public var id: UUID
    public var dateObserved: Date
    public var hijriMonthName: String
    public var locationName: String
    public var latitude: Double
    public var longitude: Double
    public var opticalMethod: String
    public var visibilityStatus: String
    public var visibilityCode: String
    public var moonAgeHours: Double
    public var elongationDegrees: Double
    public var lagTimeMinutes: Int
    public var notes: String

    public init(
        id: UUID = UUID(),
        dateObserved: Date = Date(),
        hijriMonthName: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        opticalMethod: String,
        visibilityStatus: String,
        visibilityCode: String,
        moonAgeHours: Double,
        elongationDegrees: Double,
        lagTimeMinutes: Int,
        notes: String = ""
    ) {
        self.id = id
        self.dateObserved = dateObserved
        self.hijriMonthName = hijriMonthName
        self.locationName = locationName
        self.latitude = latitude
        self.longitude = longitude
        self.opticalMethod = opticalMethod
        self.visibilityStatus = visibilityStatus
        self.visibilityCode = visibilityCode
        self.moonAgeHours = moonAgeHours
        self.elongationDegrees = elongationDegrees
        self.lagTimeMinutes = lagTimeMinutes
        self.notes = notes
    }
}

@Model
public final class FieldNoteRecord {
    public var id: UUID
    public var title: String
    public var content: String
    public var createdAt: Date
    public var skyCondition: String
    public var relatedPhase: String

    public init(
        id: UUID = UUID(),
        title: String,
        content: String,
        createdAt: Date = Date(),
        skyCondition: String = "Clear",
        relatedPhase: String = "Waxing Crescent"
    ) {
        self.id = id
        self.title = title
        self.content = content
        self.createdAt = createdAt
        self.skyCondition = skyCondition
        self.relatedPhase = relatedPhase
    }
}

@Model
public final class LunarPhaseRecord {
    public var id: UUID
    public var recordedAt: Date
    public var phaseName: String
    public var illuminationPercentage: Double
    public var moonAgeDays: Double
    public var distanceKm: Double
    public var zodiacSign: String
    public var isSupermoon: Bool

    public init(
        id: UUID = UUID(),
        recordedAt: Date = Date(),
        phaseName: String,
        illuminationPercentage: Double,
        moonAgeDays: Double,
        distanceKm: Double,
        zodiacSign: String,
        isSupermoon: Bool
    ) {
        self.id = id
        self.recordedAt = recordedAt
        self.phaseName = phaseName
        self.illuminationPercentage = illuminationPercentage
        self.moonAgeDays = moonAgeDays
        self.distanceKm = distanceKm
        self.zodiacSign = zodiacSign
        self.isSupermoon = isSupermoon
    }
}
