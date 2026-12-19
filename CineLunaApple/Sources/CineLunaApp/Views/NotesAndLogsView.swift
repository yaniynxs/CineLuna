import CineLunaCore
import SwiftData
import SwiftUI
#if os(macOS)
import AppKit
#elseif canImport(UIKit)
import UIKit
#endif

public struct NotesAndLogsView: View {
    private enum SubTab: String, CaseIterable, Identifiable {
        case notes = "Field Notes"
        case logs = "Sighting Logs"
        var id: String { rawValue }
    }

    @Environment(\.cineLunaPalette) private var palette
    @Environment(\.modelContext) private var modelContext

    @Query(sort: \FieldNoteRecord.createdAt, order: .reverse) private var notes: [FieldNoteRecord]
    @Query(sort: \SightingLogRecord.dateObserved, order: .reverse) private var sightings: [SightingLogRecord]

    @Bindable var locationService: AppleLocationAndCompassService

    @State private var selectedSubTab: SubTab = .notes
    @State private var isDateFilterEnabled: Bool = false
    @State private var filterStartDate: Date = Calendar.current.date(byAdding: .day, value: -30, to: Date()) ?? Date()
    @State private var filterEndDate: Date = Date()

    @State private var showAddNoteSheet = false
    @State private var newNoteTitle = ""
    @State private var newNoteContent = ""
    @State private var newNoteSky = "Clear"
    @State private var securityWarning: String?
    @State private var exportNotice: String?

    public init(locationService: AppleLocationAndCompassService) {
        self.locationService = locationService
    }

    private var filteredNotes: [FieldNoteRecord] {
        guard isDateFilterEnabled else { return notes }
        let cal = Calendar.current
        let start = cal.startOfDay(for: min(filterStartDate, filterEndDate))
        let endBase = cal.startOfDay(for: max(filterStartDate, filterEndDate))
        let end = cal.date(byAdding: .day, value: 1, to: endBase) ?? endBase
        return notes.filter { $0.createdAt >= start && $0.createdAt < end }
    }

    public var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Picker("View", selection: $selectedSubTab) {
                    ForEach(SubTab.allCases) { tab in
                        Text(tab.rawValue).tag(tab)
                    }
                }
                .pickerStyle(.segmented)

                if selectedSubTab == .notes {
                    notesSection
                } else {
                    sightingsSection
                }
            }
            .padding()
            .frame(maxWidth: 820)
            .frame(maxWidth: .infinity)
        }
        .background(palette.background.ignoresSafeArea())
        .sheet(isPresented: $showAddNoteSheet) {
            addNoteSheet
        }
    }

    private var notesSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            // Date Range Picker filter card
            VStack(alignment: .leading, spacing: 10) {
                Toggle("Filter Notes by Date Range", isOn: $isDateFilterEnabled)
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(palette.primaryText)

                if isDateFilterEnabled {
                    HStack(spacing: 12) {
                        DatePicker("From", selection: $filterStartDate, displayedComponents: .date)
                        DatePicker("To", selection: $filterEndDate, displayedComponents: .date)
                    }
                    .font(.caption)
                    .foregroundStyle(palette.secondaryText)
                }
            }
            .padding()
            .background(palette.surface, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(palette.outline.opacity(0.6), lineWidth: 1)
            )

            HStack {
                Text("\(filteredNotes.count) Note(s)")
                    .font(.headline)
                    .foregroundStyle(palette.primaryText)
                Spacer()
                Button {
                    showAddNoteSheet = true
                } label: {
                    Label("Add Note", systemImage: "plus.circle.fill")
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.accent)
            }

            if filteredNotes.isEmpty {
                emptyStateCard(
                    icon: "note.text",
                    title: isDateFilterEnabled ? "No notes in selected date range" : "No field notes yet",
                    subtitle: "Record sky transparency, twilight conditions, or crescent observations."
                )
            } else {
                ForEach(filteredNotes) { note in
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(note.title)
                                .font(.headline)
                                .foregroundStyle(palette.primaryText)
                            Spacer()
                            Button(role: .destructive) {
                                modelContext.delete(note)
                            } label: {
                                Image(systemName: "trash")
                                    .foregroundStyle(palette.secondaryText)
                            }
                            .buttonStyle(.plain)
                        }
                        Text(note.content)
                            .font(.subheadline)
                            .foregroundStyle(palette.secondaryText)
                        HStack {
                            Text(note.createdAt.formatted(date: .abbreviated, time: .shortened))
                            Spacer()
                            Text("\(note.skyCondition) • \(note.relatedPhase)")
                        }
                        .font(.caption)
                        .foregroundStyle(palette.accent)
                    }
                    .padding()
                    .background(palette.surface, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .stroke(palette.outline.opacity(0.6), lineWidth: 1)
                    )
                }
            }
        }
    }

    private var sightingsSection: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Text("\(sightings.count) Hilal Sighting Log(s)")
                    .font(.headline)
                    .foregroundStyle(palette.primaryText)
                Spacer()
                Button {
                    logCurrentSunsetObservation()
                } label: {
                    Label("Log Current Sunset", systemImage: "moon.haze.fill")
                }
                .buttonStyle(.borderedProminent)
                .tint(palette.accent)

                Button {
                    copySafeCsvToClipboard()
                } label: {
                    Label("Copy CSV", systemImage: "doc.on.doc")
                }
                .buttonStyle(.bordered)
                .tint(palette.accent)
            }

            if let exportNotice {
                Text(exportNotice)
                    .font(.caption.weight(.medium))
                    .foregroundStyle(palette.success)
            }

            if sightings.isEmpty {
                emptyStateCard(
                    icon: "binoculars.fill",
                    title: "No hilal sighting logs recorded",
                    subtitle: "Tap 'Log Current Sunset' to record Yallop crescent telemetry in SwiftData."
                )
            } else {
                ForEach(sightings) { log in
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text("\(log.hijriMonthName) • Class \(log.visibilityCode)")
                                .font(.headline)
                                .foregroundStyle(palette.primaryText)
                            Spacer()
                            Text(log.dateObserved.formatted(date: .abbreviated, time: .omitted))
                                .font(.caption)
                                .foregroundStyle(palette.secondaryText)
                        }
                        Text("\(log.locationName) • \(log.opticalMethod)")
                            .font(.subheadline)
                            .foregroundStyle(palette.secondaryText)
                        Text(String(format: "Age: %.1fh • Elongation: %.2f° • Lag: %dm", log.moonAgeHours, log.elongationDegrees, log.lagTimeMinutes))
                            .font(.caption)
                            .foregroundStyle(palette.accent)
                    }
                    .padding()
                    .background(palette.surface, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 14, style: .continuous)
                            .stroke(palette.outline.opacity(0.6), lineWidth: 1)
                    )
                }
            }
        }
    }

    private var addNoteSheet: some View {
        NavigationStack {
            Form {
                Section("Observation Note") {
                    TextField("Title", text: $newNoteTitle)
                    TextField("Sky Condition (e.g., Clear, Light Haze)", text: $newNoteSky)
                    TextField("Details", text: $newNoteContent, axis: .vertical)
                        .lineLimit(4...8)
                }

                if let securityWarning {
                    Section {
                        Text(securityWarning)
                            .foregroundStyle(.red)
                            .font(.caption)
                    }
                }
            }
            .navigationTitle("New Field Note")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { showAddNoteSheet = false }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveNewNote() }
                        .disabled(newNoteTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
        }
        .frame(minWidth: 340, minHeight: 300)
    }

    private func saveNewNote() {
        let combined = "\(newNoteTitle) \(newNoteContent)"
        if PromptSecuritySanitizer.containsAdversarialPayload(combined) {
            securityWarning = "Blocked suspicious script or injection syntax."
            return
        }
        let phase = MoonPhaseCalculator.calculateMoonPhase(date: Date())
        let note = FieldNoteRecord(
            title: PromptSecuritySanitizer.sanitizePromptInput(newNoteTitle, maxLength: 120),
            content: PromptSecuritySanitizer.sanitizePromptInput(newNoteContent, maxLength: 2000),
            createdAt: Date(),
            skyCondition: PromptSecuritySanitizer.sanitizePromptInput(newNoteSky, maxLength: 60),
            relatedPhase: phase.phaseName
        )
        modelContext.insert(note)
        newNoteTitle = ""
        newNoteContent = ""
        securityWarning = nil
        showAddNoteSheet = false
    }

    private func logCurrentSunsetObservation() {
        let now = Date()
        let cal = Calendar(identifier: .gregorian)
        let c = cal.dateComponents([.year, .month, .day], from: now)
        let hijri = HijriAstronomyCalculator.getTabularHijriDate(
            year: c.year ?? 2026,
            month: c.month ?? 1,
            day: c.day ?? 1
        )
        let moon = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
            year: c.year ?? 2026,
            month: c.month ?? 1,
            day: c.day ?? 1,
            latitude: locationService.latitude,
            longitude: locationService.longitude,
            altitudeMeters: locationService.elevationMeters
        )
        let record = SightingLogRecord(
            dateObserved: now,
            hijriMonthName: hijri.monthName,
            locationName: locationService.locationName,
            latitude: locationService.latitude,
            longitude: locationService.longitude,
            opticalMethod: "Binoculars / Visual",
            visibilityStatus: moon.visibilityDescription,
            visibilityCode: moon.visibilityCode,
            moonAgeHours: moon.moonAgeHours,
            elongationDegrees: moon.elongation,
            lagTimeMinutes: moon.lagTimeMinutes
        )
        modelContext.insert(record)
    }

    private func copySafeCsvToClipboard() {
        var lines = ["Date,HijriMonth,Location,Code,AgeHours,ElongationDeg,LagMinutes"]
        for log in sightings {
            let row = [
                CsvSecuritySanitizer.escape(log.dateObserved.ISO8601Format()),
                CsvSecuritySanitizer.escape(log.hijriMonthName),
                CsvSecuritySanitizer.escape(log.locationName),
                CsvSecuritySanitizer.escape(log.visibilityCode),
                String(format: "%.1f", log.moonAgeHours),
                String(format: "%.2f", log.elongationDegrees),
                "\(log.lagTimeMinutes)"
            ].joined(separator: ",")
            lines.append(row)
        }
        let csv = lines.joined(separator: "\n")
        #if os(macOS)
        NSPasteboard.general.clearContents()
        NSPasteboard.general.setString(csv, forType: .string)
        #elseif canImport(UIKit)
        UIPasteboard.general.string = csv
        #endif
        exportNotice = "Sanitized RFC-4180 CSV copied to clipboard (\(sightings.count) rows)"
    }

    private func emptyStateCard(icon: String, title: String, subtitle: String) -> some View {
        VStack(spacing: 8) {
            Image(systemName: icon)
                .font(.largeTitle)
                .foregroundStyle(palette.accent)
            Text(title)
                .font(.headline)
                .foregroundStyle(palette.primaryText)
            Text(subtitle)
                .font(.subheadline)
                .multilineTextAlignment(.center)
                .foregroundStyle(palette.secondaryText)
        }
        .frame(maxWidth: .infinity)
        .padding(24)
        .background(palette.surface, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(palette.outline.opacity(0.6), lineWidth: 1)
        )
    }
}
