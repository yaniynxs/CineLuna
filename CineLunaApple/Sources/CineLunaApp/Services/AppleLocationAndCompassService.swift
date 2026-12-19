import CoreLocation
import Foundation
import Observation

public struct ObserverPreset: Identifiable, Hashable, Sendable {
    public let id: String
    public let name: String
    public let latitude: Double
    public let longitude: Double
    public let elevationMeters: Double

    public static let presets: [ObserverPreset] = [
        ObserverPreset(id: "makkah", name: "Makkah, Saudi Arabia", latitude: 21.4225, longitude: 39.8262, elevationMeters: 277),
        ObserverPreset(id: "jakarta", name: "Jakarta, Indonesia", latitude: -6.2088, longitude: 106.8456, elevationMeters: 8),
        ObserverPreset(id: "cairo", name: "Cairo, Egypt", latitude: 30.0444, longitude: 31.2357, elevationMeters: 23),
        ObserverPreset(id: "istanbul", name: "Istanbul, Turkey", latitude: 41.0082, longitude: 28.9784, elevationMeters: 40),
        ObserverPreset(id: "london", name: "London, UK", latitude: 51.5072, longitude: -0.1276, elevationMeters: 11),
        ObserverPreset(id: "newyork", name: "New York, USA", latitude: 40.7128, longitude: -74.0060, elevationMeters: 10)
    ]
}

@Observable
public final class AppleLocationAndCompassService: NSObject, CLLocationManagerDelegate {
    public var latitude: Double = ObserverPreset.presets[1].latitude
    public var longitude: Double = ObserverPreset.presets[1].longitude
    public var elevationMeters: Double = ObserverPreset.presets[1].elevationMeters
    public var locationName: String = ObserverPreset.presets[1].name
    public var headingDegrees: Double?
    public var authorizationStatus: CLAuthorizationStatus
    public var statusMessage: String = "Using selected observatory coordinates"

    private let manager = CLLocationManager()

    public override init() {
        self.authorizationStatus = manager.authorizationStatus
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyBest
    }

    public func applyPreset(_ preset: ObserverPreset) {
        latitude = preset.latitude
        longitude = preset.longitude
        elevationMeters = preset.elevationMeters
        locationName = preset.name
        statusMessage = "Observatory set to \(preset.name)"
    }

    public func requestGPSLocation() {
        #if os(iOS)
        if authorizationStatus == .notDetermined {
            manager.requestWhenInUseAuthorization()
        }
        #else
        if authorizationStatus == .notDetermined {
            manager.requestWhenInUseAuthorization()
        }
        #endif
        manager.requestLocation()
        statusMessage = "Requesting device coordinates…"
    }

    public func startCompassHeading() {
        #if os(iOS)
        if CLLocationManager.headingAvailable() {
            manager.startUpdatingHeading()
        }
        #endif
    }

    public func stopCompassHeading() {
        #if os(iOS)
        manager.stopUpdatingHeading()
        #endif
    }

    public func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        authorizationStatus = manager.authorizationStatus
        #if os(iOS)
        if authorizationStatus == .authorizedWhenInUse || authorizationStatus == .authorizedAlways {
            manager.requestLocation()
            startCompassHeading()
        }
        #elseif os(macOS)
        if authorizationStatus == .authorizedAlways {
            manager.requestLocation()
        }
        #endif
    }

    public func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let loc = locations.last else { return }
        latitude = loc.coordinate.latitude
        longitude = loc.coordinate.longitude
        elevationMeters = max(0.0, loc.altitude)
        locationName = String(format: "GPS %.3f°, %.3f°", latitude, longitude)
        statusMessage = "Live GPS coordinates updated"
    }

    public func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        statusMessage = "GPS unavailable (\(error.localizedDescription)); using preset"
    }

    #if os(iOS)
    public func locationManager(_ manager: CLLocationManager, didUpdateHeading newHeading: CLHeading) {
        let raw = newHeading.trueHeading >= 0 ? newHeading.trueHeading : newHeading.magneticHeading
        if raw.isFinite && raw >= 0 {
            headingDegrees = raw
        }
    }
    #endif
}
