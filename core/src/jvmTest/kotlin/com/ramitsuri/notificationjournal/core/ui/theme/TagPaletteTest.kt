package com.ramitsuri.notificationjournal.core.ui.theme

import androidx.compose.ui.graphics.Color
import com.ramitsuri.notificationjournal.core.model.Tag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TagPaletteTest {
    private val sampleTags =
        (0..19).map { i ->
            Tag(
                id = "tag_$i",
                order = i,
                value = "Tag $i",
            )
        }

    private val tangerineSeed = Color(0xFF9E421B)
    private val forestSeed = colorFromHsl(145f, 0.5f, 0.5f)
    private val oceanSeed = colorFromHsl(212f, 0.5f, 0.5f)
    private val plumSeed = colorFromHsl(285f, 0.5f, 0.5f)

    @Test
    fun testNoTagResolvesToSecondaryContainer() {
        val paletteLight =
            resolveTagPalette(
                tagValue = Tag.NO_TAG.value,
                orderedTags = sampleTags,
                seedPrimaryColor = LightColorScheme.primary,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        assertEquals(LightColorScheme.secondaryContainer, paletteLight.containerBg)
        assertEquals(LightColorScheme.secondaryContainer, paletteLight.iconBg)
        assertEquals(LightColorScheme.onSecondaryContainer, paletteLight.fgColor)

        val paletteDark =
            resolveTagPalette(
                tagValue = Tag.NO_TAG.value,
                orderedTags = sampleTags,
                seedPrimaryColor = DarkColorScheme.primary,
                isDarkMode = true,
                colorScheme = DarkColorScheme,
            )
        assertEquals(DarkColorScheme.secondaryContainer, paletteDark.containerBg)
        assertEquals(DarkColorScheme.secondaryContainer, paletteDark.iconBg)
        assertEquals(DarkColorScheme.onSecondaryContainer, paletteDark.fgColor)
    }

    @Test
    fun testUnknownTagResolvesToSurfaceContainerHighest() {
        val unknownValue = "deleted_tag_value"
        val palette =
            resolveTagPalette(
                tagValue = unknownValue,
                orderedTags = sampleTags,
                seedPrimaryColor = LightColorScheme.primary,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        assertEquals(LightColorScheme.surfaceContainerHighest, palette.containerBg)
        assertEquals(LightColorScheme.surfaceContainerHighest, palette.iconBg)
        assertEquals(LightColorScheme.onSurface, palette.fgColor)
    }

    @Test
    fun testIndex0AndIndex15ResolveIdentically() {
        val tag0 = sampleTags[0].value
        val tag15 = sampleTags[15].value

        val palette0 =
            resolveTagPalette(
                tagValue = tag0,
                orderedTags = sampleTags,
                seedPrimaryColor = tangerineSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        val palette15 =
            resolveTagPalette(
                tagValue = tag15,
                orderedTags = sampleTags,
                seedPrimaryColor = tangerineSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )

        assertEquals(palette0, palette15)
    }

    @Test
    fun testDistinctOrderedTagsProduceDistinctPalettesMatchingAcrossIdenticalLists() {
        val palette0 =
            resolveTagPalette(
                tagValue = sampleTags[0].value,
                orderedTags = sampleTags,
                seedPrimaryColor = tangerineSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        val palette1 =
            resolveTagPalette(
                tagValue = sampleTags[1].value,
                orderedTags = sampleTags,
                seedPrimaryColor = tangerineSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )

        assertNotEquals(palette0, palette1)

        val palette0Again =
            resolveTagPalette(
                tagValue = sampleTags[0].value,
                orderedTags = sampleTags,
                seedPrimaryColor = tangerineSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        assertEquals(palette0, palette0Again)
    }

    @Test
    fun testHarmonizationShiftsHuesTowardSeedColorsAndWrapAround() {
        val tag10 = sampleTags[10].value
        val paletteForest =
            resolveTagPalette(
                tagValue = tag10,
                orderedTags = sampleTags,
                seedPrimaryColor = forestSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        val paletteOcean =
            resolveTagPalette(
                tagValue = tag10,
                orderedTags = sampleTags,
                seedPrimaryColor = oceanSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        val palettePlum =
            resolveTagPalette(
                tagValue = tag10,
                orderedTags = sampleTags,
                seedPrimaryColor = plumSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )

        assertNotEquals(paletteForest, paletteOcean)
        assertNotEquals(paletteOcean, palettePlum)

        val tag1 = sampleTags[1].value
        val paletteWrapTangerine =
            resolveTagPalette(
                tagValue = tag1,
                orderedTags = sampleTags,
                seedPrimaryColor = tangerineSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        val paletteWrapOcean =
            resolveTagPalette(
                tagValue = tag1,
                orderedTags = sampleTags,
                seedPrimaryColor = oceanSeed,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )

        assertNotEquals(paletteWrapTangerine, paletteWrapOcean)
    }

    @Test
    fun testContrastPolarityInLightAndDarkModes() {
        val tag0 = sampleTags[0].value

        val paletteLight =
            resolveTagPalette(
                tagValue = tag0,
                orderedTags = sampleTags,
                seedPrimaryColor = LightColorScheme.primary,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        val lightContainerL = extractLightness(paletteLight.containerBg)
        val lightFgL = extractLightness(paletteLight.fgColor)
        assertTrue(lightFgL < lightContainerL)

        val paletteDark =
            resolveTagPalette(
                tagValue = tag0,
                orderedTags = sampleTags,
                seedPrimaryColor = DarkColorScheme.primary,
                isDarkMode = true,
                colorScheme = DarkColorScheme,
            )
        val darkContainerL = extractLightness(paletteDark.containerBg)
        val darkNestedL = extractLightness(paletteDark.containerNested)
        val darkFgL = extractLightness(paletteDark.fgColor)
        assertTrue(darkFgL > darkNestedL)
        assertTrue(darkNestedL > darkContainerL)

        val lightNestedL = extractLightness(paletteLight.containerNested)
        assertTrue(lightNestedL > lightContainerL)
        assertTrue(lightFgL < lightNestedL)
    }

    @Test
    fun testTenPercentHarmonizationTowardSeedHue() {
        val tag0Hue = TAG_BASE_HUES[0] // 222f
        val seedColor = colorFromHsl(18f, 0.7f, 0.5f)
        val palette =
            resolveTagPalette(
                tagValue = sampleTags[0].value,
                orderedTags = sampleTags,
                seedPrimaryColor = seedColor,
                isDarkMode = false,
                colorScheme = LightColorScheme,
            )
        // Shortest arc from 222 to 18 is +156 -> 10% is +15.6 -> ~237.6
        val resolvedHue = extractHue(palette.containerBg)
        val expectedHue = (tag0Hue + 15.6f) % 360f
        assertTrue(kotlin.math.abs(resolvedHue - expectedHue) < 2f)
    }
}
