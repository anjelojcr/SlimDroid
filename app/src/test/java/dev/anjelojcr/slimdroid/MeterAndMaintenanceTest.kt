package dev.anjelojcr.slimdroid

import dev.anjelojcr.slimdroid.tools.FullMeterSnapshot
import dev.anjelojcr.slimdroid.tools.SystemMeterMetric
import dev.anjelojcr.slimdroid.tools.SystemMeterReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MeterAndMaintenanceTest {

    @Test
    fun normalizesGpuAndCpuFrequenciesAcrossUnits() {
        assertEquals(650, SystemMeterReader.normalizeFreqToMhz(650_000_000L)) // Hz -> MHz
        assertEquals(2400, SystemMeterReader.normalizeFreqToMhz(2_400_000L))  // kHz -> MHz
        assertEquals(810, SystemMeterReader.normalizeFreqToMhz(810L))         // MHz -> MHz
        assertEquals(0, SystemMeterReader.normalizeFreqToMhz(0L))
    }

    @Test
    fun normalizesThermalZonesAndFormatsAll8Metrics() {
        assertEquals(42.5f, SystemMeterReader.normalizeTempCelsius(42500f)!!, 0.01f)
        assertEquals(38.0f, SystemMeterReader.normalizeTempCelsius(380f)!!, 0.01f)
        assertEquals(36.5f, SystemMeterReader.normalizeTempCelsius(36.5f)!!, 0.01f)
        assertNull(SystemMeterReader.normalizeTempCelsius(0f))

        val snap = FullMeterSnapshot(
            fps = 120,
            cpuFreqMhz = 2850,
            cpuTempC = 43.2f,
            gpuFreqMhz = 680,
            ramUsedMb = 4096,
            ramTotalMb = 8192,
            ramAvailMb = 4096,
            batteryLevelPct = 85,
            batteryTempC = 34.5f,
            batteryCurrentMa = -420f
        )
        assertEquals("120 FPS", SystemMeterReader.formatMetricValue(SystemMeterMetric.FPS, snap))
        assertEquals("2850 MHz", SystemMeterReader.formatMetricValue(SystemMeterMetric.CPU_FREQ, snap))
        assertEquals("680 MHz", SystemMeterReader.formatMetricValue(SystemMeterMetric.GPU_FREQ, snap))
        assertEquals("85%", SystemMeterReader.formatMetricValue(SystemMeterMetric.BATTERY_LEVEL, snap))
        assertEquals("4096/8192 MB (50%)", SystemMeterReader.formatMetricValue(SystemMeterMetric.RAM, snap))
    }
}
