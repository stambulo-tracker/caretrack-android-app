package com.stambulo.caretrack.designtokens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CareTrackTokenTest {
    @Test
    fun `spacing scale is strictly increasing`() {
        val spacing = CareTrackSpacing()
        val values =
            listOf(
                spacing.extraSmall,
                spacing.small,
                spacing.medium,
                spacing.large,
                spacing.extraLarge,
                spacing.huge,
            ).map { it.value }

        assertTrue(values.zipWithNext().all { (first, second) -> first < second })
    }

    @Test
    fun `minimum touch target follows Android accessibility guidance`() {
        assertEquals(48f, CareTrackSizes().minimumTouchTarget.value)
    }
}
