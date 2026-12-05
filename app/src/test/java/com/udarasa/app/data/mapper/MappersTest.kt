package com.udarasa.app.data.mapper

import com.udarasa.app.data.remote.dto.AirQualityResponseDto
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class MappersTest {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Potongan respons nyata `curl …/v1/air-quality?latitude=-7.797&longitude=110.370…` (5 Des 2026):
     * jam 00–02 hari pertama dan ekor hari ke-5 (07:00 lengkap, 08:00 hanya indeks AQI, 09:00–10:00 semuanya null),
     * ditambah variabel `us_aqi_pm2_5` yang kini diminta aplikasi.
     */
    private val sample = """
        {
          "latitude": -7.7999954,
          "longitude": 110.399994,
          "generationtime_ms": 0.5565881729125977,
          "utc_offset_seconds": 25200,
          "timezone": "Asia/Jakarta",
          "timezone_abbreviation": "GMT+7",
          "elevation": 101.0,
          "current_units": { "time": "iso8601", "interval": "seconds", "pm2_5": "μg/m³", "pm10": "μg/m³", "us_aqi": "USAQI" },
          "current": { "time": "2026-12-05T02:00", "interval": 3600, "pm2_5": 47.7, "pm10": 49.6, "us_aqi": 102, "us_aqi_pm2_5": 101 },
          "hourly_units": { "time": "iso8601", "pm2_5": "μg/m³", "pm10": "μg/m³", "us_aqi": "USAQI" },
          "hourly": {
            "time": ["2026-12-05T00:00", "2026-12-05T01:00", "2026-12-05T02:00",
                     "2026-12-09T07:00", "2026-12-09T08:00", "2026-12-09T09:00", "2026-12-09T10:00"],
            "pm2_5": [31.0, 39.3, 47.7, 144.4, null, null, null],
            "pm10": [33.1, 41.4, 49.6, 144.4, null, null, null],
            "us_aqi": [104, 103, 102, 171, 171, null, null],
            "us_aqi_pm2_5": [104, 103, 101, 171, 170, null, null]
          }
        }
    """.trimIndent()

    private val fetchedAt = 1_765_000_000_000L

    private fun parse(text: String = sample): AirQualityResponseDto = json.decodeFromString(text)

    private fun millis(isoUtc: String): Long = Instant.parse(isoUtc).toEpochMilli()

    @Test
    fun dto_parsesRealJson() {
        val dto = parse()
        assertEquals(25200, dto.utcOffsetSeconds)
        assertEquals("Asia/Jakarta", dto.timezone)
        val current = requireNotNull(dto.current) { "current null" }
        assertEquals(47.7, requireNotNull(current.pm25) { "pm25 null" }, 1e-9)
        assertEquals(102.0, requireNotNull(current.usAqi) { "usAqi null" }, 1e-9)
        assertEquals(101.0, requireNotNull(current.usAqiPm25) { "usAqiPm25 null" }, 1e-9)
        val hourly = requireNotNull(dto.hourly) { "hourly null" }
        assertEquals(7, hourly.time.size)
        assertNull(hourly.pm25[4])
        assertEquals(171.0, requireNotNull(hourly.usAqi[4]) { "usAqi[4] null" }, 1e-9)
        assertEquals(170.0, requireNotNull(hourly.usAqiPm25[4]) { "usAqiPm25[4] null" }, 1e-9)
    }

    @Test
    fun toEntities_currentFirst_withUtcOffsetApplied() {
        val entities = parse().toEntities(fetchedAt)
        val current = entities.first()
        assertFalse(current.isForecast)
        assertEquals(millis("2026-12-04T19:00:00Z"), current.observedAt)
        assertEquals(fetchedAt, current.fetchedAt)
        assertEquals(102, current.usAqi)
        assertEquals(101, current.usAqiPm25)
        assertEquals(-7.7999954, current.latitude, 1e-9)
        assertEquals(110.399994, current.longitude, 1e-9)
    }

    @Test
    fun toEntities_skipsHoursWhereAllValuesAreNull() {
        val forecast = parse().toEntities(fetchedAt).filter { it.isForecast }
        assertEquals(5, forecast.size)
        assertEquals(millis("2026-12-04T17:00:00Z"), forecast.first().observedAt)
        val partial = forecast.last()
        assertEquals(millis("2026-12-09T01:00:00Z"), partial.observedAt)
        assertNull(partial.pm25)
        assertNull(partial.pm10)
        assertEquals(171, partial.usAqi)
        assertEquals(170, partial.usAqiPm25)
    }

    @Test
    fun toEntities_toDomain_keepsValuesAndSource() {
        val domain = parse().toEntities(fetchedAt).map { it.toDomain() }
        assertEquals(6, domain.size)
        assertTrue(domain.all { it.source == OPEN_METEO_SOURCE })
        assertEquals(listOf(false, true, true, true, true, true), domain.map { it.isForecast })
        assertEquals(listOf(47.7, 31.0, 39.3, 47.7, 144.4, null), domain.map { it.pm25 })
        assertEquals(listOf(102, 104, 103, 102, 171, 171), domain.map { it.usAqi })
        assertEquals(listOf(101, 104, 103, 101, 171, 170), domain.map { it.usAqiPm25 })
    }

    @Test
    fun toEntities_differentOffset_shiftsObservedAt() {
        val utc = parse(sample.replace("\"utc_offset_seconds\": 25200", "\"utc_offset_seconds\": 0"))
        val wib = parse()
        val shift = utc.toEntities(fetchedAt).first().observedAt - wib.toEntities(fetchedAt).first().observedAt
        assertEquals(7 * 60 * 60 * 1000L, shift)
    }

    @Test
    fun toEntities_missingSections_returnsEmptyOrPartial() {
        assertTrue(parse("""{ "latitude": -7.8, "longitude": 110.4 }""").toEntities(fetchedAt).isEmpty())
        assertTrue(parse("""{ "current": { "time": "2026-12-05T02:00", "pm2_5": 10.0 } }""").toEntities(fetchedAt).isEmpty())
        val onlyCurrent = parse(
            """{ "latitude": -7.8, "longitude": 110.4, "utc_offset_seconds": 25200,
                 "current": { "time": "2026-12-05T02:00", "pm2_5": 10.0 } }""",
        ).toEntities(fetchedAt)
        assertEquals(1, onlyCurrent.size)
        assertNull(onlyCurrent.first().usAqi)
        assertNull(onlyCurrent.first().usAqiPm25)
    }

    @Test
    fun toEntities_hourWithOnlyUsAqiPm25_isKept() {
        val forecast = parse(
            """{ "latitude": -7.8, "longitude": 110.4, "utc_offset_seconds": 25200,
                 "hourly": { "time": ["2026-12-05T00:00", "2026-12-05T01:00"],
                             "pm2_5": [null, null], "pm10": [null, null], "us_aqi": [null, null],
                             "us_aqi_pm2_5": [88.4, null] } }""",
        ).toEntities(fetchedAt)
        assertEquals(1, forecast.size)
        assertEquals(88, forecast.single().usAqiPm25)
        assertNull(forecast.single().usAqi)
    }

    @Test
    fun entityDomainRoundTrip_keepsUsAqiPm25() {
        val entity = parse().toEntities(fetchedAt).first()
        assertEquals(entity, entity.toDomain().toEntity(fetchedAt))
    }
}
