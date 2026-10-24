package com.stambulo.caretrack.feature.devicemap

import com.stambulo.caretrack.data.repository.DeviceLocation
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class MapPointGeometryTest {
    @Test fun `marker uses longitude latitude order and accepts zero coordinates`() {
        val point = DeviceLocation(47.01, 28.86, 12f, 1_000)
        val geometry = Json.parseToJsonElement(point.mapPointGeoJson()).jsonObject["geometry"]!!.jsonObject
        val coordinates = geometry["coordinates"]!!.jsonArray.map { it.jsonPrimitive.double }
        assertEquals(listOf(28.86, 47.01), coordinates)
        val zero = point.copy(latitude = 0.0, longitude = 0.0)
        val zeroGeometry = Json.parseToJsonElement(zero.mapPointGeoJson()).jsonObject["geometry"]!!.jsonObject
        assertEquals(listOf(0.0, 0.0), zeroGeometry["coordinates"]!!.jsonArray.map { it.jsonPrimitive.double })
    }
}
