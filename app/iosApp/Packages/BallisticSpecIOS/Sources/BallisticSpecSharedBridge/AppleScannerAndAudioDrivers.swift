import Foundation
import Shared
#if canImport(AVFoundation)
@preconcurrency import AVFoundation
#endif
#if canImport(AudioToolbox)
import AudioToolbox
#endif
#if canImport(CoreImage)
import CoreImage
#endif
#if canImport(UIKit)
import UIKit
#endif

/// Bridges Apple `CoreImage` (`CIPerspectiveCorrection` + contrast filter) into `IosVisionKitDocumentScannerEngine`.
public final class AppleDocumentScannerDriver: @unchecked Sendable {
    private let engine: IosVisionKitDocumentScannerEngine

    public init(engine: IosVisionKitDocumentScannerEngine) {
        self.engine = engine
        engine.onCropImage = { sourceUri, tlX, tlY, trX, trY, brX, brY, blX, blY, canvasW, canvasH, rotationDeg, applyMagicColor in
            Self.performPerspectiveCrop(
                sourceUri: sourceUri,
                tl: CGPoint(x: CGFloat(tlX.floatValue), y: CGFloat(tlY.floatValue)),
                tr: CGPoint(x: CGFloat(trX.floatValue), y: CGFloat(trY.floatValue)),
                br: CGPoint(x: CGFloat(brX.floatValue), y: CGFloat(brY.floatValue)),
                bl: CGPoint(x: CGFloat(blX.floatValue), y: CGFloat(blY.floatValue)),
                canvasWidth: CGFloat(canvasW.floatValue),
                canvasHeight: CGFloat(canvasH.floatValue),
                rotationDegrees: CGFloat(rotationDeg.floatValue),
                applyMagicColor: applyMagicColor.boolValue
            )
        }
    }

    private static func performPerspectiveCrop(
        sourceUri: String,
        tl: CGPoint,
        tr: CGPoint,
        br: CGPoint,
        bl: CGPoint,
        canvasWidth: CGFloat,
        canvasHeight: CGFloat,
        rotationDegrees: CGFloat,
        applyMagicColor: Bool
    ) -> String? {
        #if canImport(UIKit) && canImport(CoreImage)
        guard canvasWidth > 0, canvasHeight > 0 else { return nil }
        let fileURL: URL
        if sourceUri.hasPrefix("file://"), let parsed = URL(string: sourceUri) {
            fileURL = parsed
        } else {
            fileURL = URL(fileURLWithPath: sourceUri)
        }
        guard let rawImage = UIImage(contentsOfFile: fileURL.path),
              let rotatedImage = renderOrientedImage(rawImage, extraRotationDegrees: rotationDegrees),
              let ciInput = CIImage(image: rotatedImage)
        else {
            return nil
        }

        let bmpW = ciInput.extent.width
        let bmpH = ciInput.extent.height
        guard bmpW > 0, bmpH > 0 else { return nil }

        let scale = min(canvasWidth / bmpW, canvasHeight / bmpH)
        guard scale.isFinite, scale > 0 else { return nil }
        let drawWidth = bmpW * scale
        let left = (canvasWidth - drawWidth) / 2.0

        func toCiVector(_ canvasPoint: CGPoint) -> CIVector {
            let bx = max(0, min(bmpW, (canvasPoint.x - left) / scale))
            let by = max(0, min(bmpH, canvasPoint.y / scale))
            // CoreImage uses a bottom-left origin while canvas uses top-left origin.
            return CIVector(x: bx, y: bmpH - by)
        }

        guard let perspective = CIFilter(name: "CIPerspectiveCorrection") else { return nil }
        perspective.setValue(ciInput, forKey: kCIInputImageKey)
        perspective.setValue(toCiVector(tl), forKey: "inputTopLeft")
        perspective.setValue(toCiVector(tr), forKey: "inputTopRight")
        perspective.setValue(toCiVector(br), forKey: "inputBottomRight")
        perspective.setValue(toCiVector(bl), forKey: "inputBottomLeft")

        guard var outputImage = perspective.outputImage else { return nil }
        if applyMagicColor, let controls = CIFilter(name: "CIColorControls") {
            controls.setValue(outputImage, forKey: kCIInputImageKey)
            controls.setValue(1.25, forKey: kCIInputContrastKey)
            controls.setValue(1.05, forKey: kCIInputSaturationKey)
            outputImage = controls.outputImage ?? outputImage
        }

        let context = CIContext()
        guard let cgImage = context.createCGImage(outputImage, from: outputImage.extent) else {
            return nil
        }
        let finalImage = UIImage(cgImage: cgImage)
        guard let jpegData = finalImage.jpegData(compressionQuality: 0.92) else { return nil }

        let fm = FileManager.default
        let cacheBase = fm.urls(for: .cachesDirectory, in: .userDomainMask).first ?? fm.temporaryDirectory
        let scanDir = cacheBase.appendingPathComponent("ballisticspec_scans", isDirectory: true)
        try? fm.createDirectory(at: scanDir, withIntermediateDirectories: true)

        var dirValues = URLResourceValues()
        dirValues.isExcludedFromBackup = true
        var mutableDir = scanDir
        try? mutableDir.setResourceValues(dirValues)

        var outURL = scanDir.appendingPathComponent("scan_\(UUID().uuidString).jpg")
        do {
            try jpegData.write(to: outURL, options: .atomic)
            var fileValues = URLResourceValues()
            fileValues.isExcludedFromBackup = true
            try? outURL.setResourceValues(fileValues)
            return outURL.absoluteString
        } catch {
            return nil
        }
        #else
        return nil
        #endif
    }

    #if canImport(UIKit)
    private static func renderOrientedImage(_ image: UIImage, extraRotationDegrees: CGFloat) -> UIImage? {
        let baseSize = image.size
        guard baseSize.width > 0, baseSize.height > 0 else { return nil }
        let normalizedTurns = (Int(extraRotationDegrees.rounded()) % 360 + 360) % 360
        let swapAxes = normalizedTurns == 90 || normalizedTurns == 270
        let targetSize = swapAxes ? CGSize(width: baseSize.height, height: baseSize.width) : baseSize

        let format = UIGraphicsImageRendererFormat()
        format.scale = 1.0
        let renderer = UIGraphicsImageRenderer(size: targetSize, format: format)
        return renderer.image { ctx in
            let cg = ctx.cgContext
            cg.translateBy(x: targetSize.width / 2, y: targetSize.height / 2)
            cg.rotate(by: CGFloat(normalizedTurns) * .pi / 180.0)
            image.draw(in: CGRect(x: -baseSize.width / 2, y: -baseSize.height / 2, width: baseSize.width, height: baseSize.height))
        }
    }
    #endif
}

/// Bridges Apple `AVAudioSession` + `AVAudioEngine` 48 kHz tap and start buzzer synthesis
/// into shared KMP `IosAvAudioShotTimerController` (`ShotDetector`).
public final class AppleAudioShotTimerDriver: @unchecked Sendable {
    private let controller: IosAvAudioShotTimerController
    private let stateLock = NSLock()

    #if canImport(AVFoundation)
    private var captureEngine: AVAudioEngine?
    private var buzzerEngine: AVAudioEngine?
    private var buzzerPlayer: AVAudioPlayerNode?
    #endif

    public init(controller: IosAvAudioShotTimerController) {
        self.controller = controller
        controller.onStartAudioCapture = { [weak self] in
            self?.startCapture()
        }
        controller.onStopAudioCapture = { [weak self] in
            self?.stopCapture()
        }
        controller.onPlayBuzzer = { [weak self] in
            self?.playStartBuzzer()
        }
    }

    public func startCapture() {
        #if canImport(AVFoundation) && os(iOS)
        stateLock.lock()
        defer { stateLock.unlock() }
        guard captureEngine == nil else { return }

        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .measurement, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setPreferredSampleRate(48_000)
            try session.setActive(true)
        } catch {
            return
        }

        let engine = AVAudioEngine()
        let inputNode = engine.inputNode
        let format = inputNode.outputFormat(forBus: 0)
        guard format.channelCount > 0, format.sampleRate > 0 else { return }

        let targetRate = Int32(format.sampleRate)
        let weakController = controller
        inputNode.installTap(onBus: 0, bufferSize: 1024, format: format) { buffer, _ in
            guard let channel = buffer.floatChannelData?[0] else { return }
            let count = Int(buffer.frameLength)
            guard count > 0 else { return }
            let pcm = weakController.allocatePcmBuffer(size: Int32(count))
            for i in 0..<count {
                pcm.set(index: Int32(i), value: channel[i])
            }
            let nowNs = Int64(ProcessInfo.processInfo.systemUptime * 1_000_000_000.0)
            weakController.feedPcmChunk(samples: pcm, frameCount: Int32(count), sampleRate: targetRate, timestampNanos: nowNs)
        }

        do {
            try engine.start()
            captureEngine = engine
        } catch {
            inputNode.removeTap(onBus: 0)
        }
        #endif
    }

    public func stopCapture() {
        #if canImport(AVFoundation) && os(iOS)
        stateLock.lock()
        defer { stateLock.unlock() }
        captureEngine?.inputNode.removeTap(onBus: 0)
        captureEngine?.stop()
        captureEngine = nil
        #endif
    }

    public func playStartBuzzer() {
        #if canImport(AVFoundation) && os(iOS)
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playAndRecord, mode: .default, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setActive(true)

            let engine = buzzerEngine ?? AVAudioEngine()
            let player = buzzerPlayer ?? AVAudioPlayerNode()
            if buzzerEngine == nil {
                engine.attach(player)
                buzzerEngine = engine
                buzzerPlayer = player
            }
            let sampleRate: Double = 48_000
            let frameCount = AVAudioFrameCount(sampleRate * 0.22)
            guard let format = AVAudioFormat(standardFormatWithSampleRate: sampleRate, channels: 1),
                  let buffer = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: frameCount)
            else {
                #if canImport(AudioToolbox)
                AudioServicesPlaySystemSound(1057)
                #endif
                return
            }
            buffer.frameLength = frameCount
            if let data = buffer.floatChannelData?[0] {
                for i in 0..<Int(frameCount) {
                    let phase = 2.0 * Double.pi * 3000.0 * Double(i) / sampleRate
                    data[i] = Float(sin(phase)) * 0.65
                }
            }
            engine.connect(player, to: engine.mainMixerNode, format: format)
            if !engine.isRunning {
                try engine.start()
            }
            player.stop()
            player.scheduleBuffer(buffer, at: nil, options: [], completionHandler: nil)
            player.play()
        } catch {
            #if canImport(AudioToolbox)
            AudioServicesPlaySystemSound(1057)
            #endif
        }
        #endif
    }
}
