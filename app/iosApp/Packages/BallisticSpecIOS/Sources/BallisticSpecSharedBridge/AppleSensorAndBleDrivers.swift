import Foundation
import Shared
#if canImport(CoreBluetooth)
import CoreBluetooth
#endif
#if canImport(CoreMotion)
import CoreMotion
#endif

/// Bridges Apple `CoreMotion` (`CMMotionManager` pitch/roll/heading + `CMAltimeter` pressure) into
/// `IosCoreMotionSensorRepository` without leaking Apple frameworks into Kotlin/Native cinterop.
public final class AppleMotionDriver: @unchecked Sendable {
    private let repository: IosCoreMotionSensorRepository
    #if canImport(CoreMotion)
    private let motionManager = CMMotionManager()
    private let altimeter = CMAltimeter()
    private var latestPressureHpa: Float?
    private var latestPitchDeg: Float = 0
    private var latestRollDeg: Float = 0
    private var latestAzimuthDeg: Float = 0
    #endif

    public init(repository: IosCoreMotionSensorRepository) {
        self.repository = repository
        repository.onStartMonitoring = { [weak self] in
            self?.start()
        }
        repository.onStopMonitoring = { [weak self] in
            self?.stop()
        }
    }

    public func start() {
        #if canImport(CoreMotion)
        let barometerAvailable = CMAltimeter.isRelativeAltitudeAvailable()
        if barometerAvailable {
            altimeter.startRelativeAltitudeUpdates(to: .main) { [weak self] data, _ in
                guard let self, let data else { return }
                // CMAltitudeData.pressure is reported in kilopascals; 1 kPa = 10 hPa.
                self.latestPressureHpa = Float(data.pressure.doubleValue * 10.0)
                self.emitSnapshot(barometerAvailable: true, orientationAvailable: self.motionManager.isDeviceMotionAvailable)
            }
        }

        if motionManager.isDeviceMotionAvailable {
            motionManager.deviceMotionUpdateInterval = 0.1
            let frames = CMMotionManager.availableAttitudeReferenceFrames()
            let frame: CMAttitudeReferenceFrame = frames.contains(.xMagneticNorthZVertical)
                ? .xMagneticNorthZVertical
                : .xArbitraryZVertical
            motionManager.startDeviceMotionUpdates(using: frame, to: .main) { [weak self] motion, _ in
                guard let self, let motion else { return }
                self.latestPitchDeg = Float(motion.attitude.pitch * 180.0 / .pi)
                self.latestRollDeg = Float(motion.attitude.roll * 180.0 / .pi)
                if motion.heading >= 0 {
                    self.latestAzimuthDeg = Float(motion.heading)
                }
                self.emitSnapshot(barometerAvailable: barometerAvailable, orientationAvailable: true)
            }
        } else {
            emitSnapshot(barometerAvailable: barometerAvailable, orientationAvailable: false)
        }
        #endif
    }

    public func stop() {
        #if canImport(CoreMotion)
        motionManager.stopDeviceMotionUpdates()
        altimeter.stopRelativeAltitudeUpdates()
        #endif
    }

    #if canImport(CoreMotion)
    private func emitSnapshot(barometerAvailable: Bool, orientationAvailable: Bool) {
        repository.publishReading(
            hasPressure: latestPressureHpa != nil,
            pressureHpa: latestPressureHpa ?? 0,
            pitchDegrees: latestPitchDeg,
            rollDegrees: latestRollDeg,
            azimuthDegrees: latestAzimuthDeg,
            isBarometerAvailable: barometerAvailable,
            isOrientationAvailable: orientationAvailable
        )
    }
    #endif
}

/// Bridges Apple `CoreBluetooth` Environmental Sensing GATT traffic into `IosCoreBluetoothBleRepository`,
/// routing raw characteristic bytes through shared KMP `BleGattPacketParser`.
public final class AppleBluetoothDriver: NSObject, @unchecked Sendable {
    private let repository: IosCoreBluetoothBleRepository
    #if canImport(CoreBluetooth)
    private var centralManager: CBCentralManager?
    private var discoveredPeripherals: [String: CBPeripheral] = [:]
    private var connectedPeripheral: CBPeripheral?
    private var pendingScan = false
    private var pendingConnectAddress: String?
    #endif

    public init(repository: IosCoreBluetoothBleRepository) {
        self.repository = repository
        super.init()
        repository.onStartScanRequested = { [weak self] in
            self?.beginScan()
        }
        repository.onStopScanRequested = { [weak self] in
            self?.endScan()
        }
        repository.onConnectRequested = { [weak self] address in
            self?.connectToPeripheral(address: address)
        }
        repository.onDisconnectRequested = { [weak self] in
            self?.disconnectPeripheral()
        }
    }

    private func beginScan() {
        #if canImport(CoreBluetooth)
        let manager = ensureCentralManager()
        pendingScan = true
        guard manager.state == .poweredOn else { return }
        manager.scanForPeripherals(withServices: [CBUUID(string: "181A")], options: nil)
        #endif
    }

    private func endScan() {
        #if canImport(CoreBluetooth)
        pendingScan = false
        centralManager?.stopScan()
        #endif
    }

    private func connectToPeripheral(address: String) {
        #if canImport(CoreBluetooth)
        let manager = ensureCentralManager()
        pendingConnectAddress = address
        guard manager.state == .poweredOn, let peripheral = discoveredPeripherals[address] else {
            return
        }
        pendingConnectAddress = nil
        manager.connect(peripheral, options: nil)
        #endif
    }

    private func disconnectPeripheral() {
        #if canImport(CoreBluetooth)
        if let connectedPeripheral {
            centralManager?.cancelPeripheralConnection(connectedPeripheral)
            self.connectedPeripheral = nil
        }
        #endif
    }

    #if canImport(CoreBluetooth)
    private func ensureCentralManager() -> CBCentralManager {
        if let centralManager {
            return centralManager
        }
        let created = CBCentralManager(delegate: self, queue: .main)
        self.centralManager = created
        return created
    }
    #endif
}

#if canImport(CoreBluetooth)
extension AppleBluetoothDriver: CBCentralManagerDelegate, CBPeripheralDelegate {
    public func centralManagerDidUpdateState(_ central: CBCentralManager) {
        switch central.state {
        case .poweredOn:
            if pendingScan {
                central.scanForPeripherals(withServices: [CBUUID(string: "181A")], options: nil)
            }
            if let address = pendingConnectAddress, let peripheral = discoveredPeripherals[address] {
                pendingConnectAddress = nil
                central.connect(peripheral, options: nil)
            }
        case .unauthorized, .unsupported, .poweredOff:
            repository.publishConnectionState(state: .error)
        default:
            break
        }
    }

    public func centralManager(
        _ central: CBCentralManager,
        didDiscover peripheral: CBPeripheral,
        advertisementData: [String: Any],
        rssi RSSI: NSNumber
    ) {
        let address = peripheral.identifier.uuidString
        discoveredPeripherals[address] = peripheral
        repository.publishDiscoveredDevice(
            name: peripheral.name ?? (advertisementData[CBAdvertisementDataLocalNameKey] as? String) ?? "BLE Sensor",
            address: address,
            rssi: Int32(clamping: RSSI.intValue)
        )
    }

    public func centralManager(_ central: CBCentralManager, didConnect peripheral: CBPeripheral) {
        connectedPeripheral = peripheral
        peripheral.delegate = self
        repository.publishConnectionState(state: .connected)
        peripheral.discoverServices([CBUUID(string: "181A")])
    }

    public func centralManager(_ central: CBCentralManager, didFailToConnect peripheral: CBPeripheral, error: Error?) {
        repository.publishConnectionState(state: .error)
    }

    public func centralManager(_ central: CBCentralManager, didDisconnectPeripheral peripheral: CBPeripheral, error: Error?) {
        if connectedPeripheral?.identifier == peripheral.identifier {
            connectedPeripheral = nil
        }
        repository.publishConnectionState(state: .disconnected)
    }

    public func peripheral(_ peripheral: CBPeripheral, didDiscoverServices error: Error?) {
        guard error == nil, let services = peripheral.services else { return }
        for service in services {
            peripheral.discoverCharacteristics(nil, for: service)
        }
    }

    public func peripheral(
        _ peripheral: CBPeripheral,
        didDiscoverCharacteristicsFor service: CBService,
        error: Error?
    ) {
        guard error == nil, let characteristics = service.characteristics else { return }
        for characteristic in characteristics {
            if characteristic.properties.contains(.read) {
                peripheral.readValue(for: characteristic)
            }
            if characteristic.properties.contains(.notify) {
                peripheral.setNotifyValue(true, for: characteristic)
            }
        }
    }

    public func peripheral(
        _ peripheral: CBPeripheral,
        didUpdateValueFor characteristic: CBCharacteristic,
        error: Error?
    ) {
        guard error == nil, let data = characteristic.value else { return }
        let hex = data.map { String(format: "%02x", $0) }.joined()
        repository.publishGattPayloadHex(
            deviceName: peripheral.name ?? "BLE Sensor",
            characteristicUuid: characteristic.uuid.uuidString,
            hexPayload: hex
        )
    }
}
#endif
