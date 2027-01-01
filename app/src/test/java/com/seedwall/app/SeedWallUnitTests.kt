package com.seedwall.app

import com.seedwall.app.automation.AutoCatchUpLogic
import com.seedwall.app.data.backup.BackupManager
import com.seedwall.app.data.backup.BackupParseResult
import com.seedwall.app.data.db.CollectionEntity
import com.seedwall.app.data.db.RecipeEntity
import com.seedwall.app.data.prefs.UserPreferences
import com.seedwall.app.data.recipes.StarterRecipes
import com.seedwall.app.domain.astro.AstroMath
import com.seedwall.app.domain.model.EngineCategory
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.NavBarStyle
import com.seedwall.app.domain.render.ProceduralRenderer
import com.seedwall.app.domain.seed.DeterministicRandom
import com.seedwall.app.domain.seed.SeedCatalog
import com.seedwall.app.domain.seed.SeedCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

class SeedWallUnitTests {

    @Test
    fun deterministicRandom_reproducesExactSequence() {
        val a = DeterministicRandom(42188L)
        val b = DeterministicRandom(42188L)
        repeat(20) {
            assertEquals(a.nextLong(), b.nextLong())
        }
    }

    @Test
    fun engineCatalog_has65UniqueEnginesWithUniquePrefixes() {
        assertEquals(65, EngineType.entries.size)
        val prefixes = EngineType.entries.map { it.prefix.uppercase() }
        assertEquals("Duplicate engine prefix found!", prefixes.size, prefixes.toSet().size)
        // Every engine must resolve cleanly in ProceduralRenderer
        for (engine in EngineType.entries) {
            assertNotNull("Missing renderer for $engine", ProceduralRenderer.engineFor(engine))
        }
        // Every category except ALL must contain engines
        for (cat in EngineCategory.entries.filter { it != EngineCategory.ALL }) {
            assertTrue("Category $cat has no engines", EngineType.entries.any { it.category == cat })
        }
    }

    @Test
    fun seedCode_roundTripMatchesAll65EnginesAndSeed() {
        for (engine in EngineType.entries) {
            val code = SeedCodec.encodeSeedCode(engine, 12345L)
            val decoded = SeedCodec.decodeSeedCode(code)
            assertNotNull("Failed to decode $code", decoded)
            assertEquals(engine, decoded!!.engine)
            assertEquals(12345L, decoded.seed)
            assertEquals(code, decoded.code)
        }
    }

    @Test
    fun seedCode_invalidInputReturnsNull() {
        assertNull(SeedCodec.decodeSeedCode("INVALID"))
        assertNull(SeedCodec.decodeSeedCode("XXXX-1234"))
        assertNull(SeedCodec.decodeSeedCode("TOPO-12"))
    }

    @Test
    fun recipeJson_andQrPayloadRoundTrip() {
        val original = StarterRecipes.buildAll().first { it.text.enabled }
        val json = SeedCodec.toJson(original)
        val parsed = SeedCodec.fromJson(json)
        assertNotNull(parsed)
        assertEquals(original.code, parsed!!.code)
        assertEquals(original.text.content, parsed.text.content)
        assertEquals(original.text.depthBehind, parsed.text.depthBehind)

        val qr = SeedCodec.toQrPayload(original)
        val qrParsed = SeedCodec.fromQrPayload(qr)
        assertNotNull(qrParsed)
        assertEquals(original.seed, qrParsed!!.seed)
    }

    @Test
    fun starterRecipes_contains325PlusTemplatesAcrossAll65Engines() {
        val starters = StarterRecipes.buildAll()
        assertTrue("Expected >= 325 starters, got ${starters.size}", starters.size >= 325)
        val enginesPresent = starters.map { it.engine }.toSet()
        assertEquals(EngineType.entries.toSet(), enginesPresent)
        assertEquals(20, SeedCatalog.palettes.size)
        assertEquals(12, SeedCatalog.fonts.count { !it.isHindi })
        assertEquals(12, SeedCatalog.fonts.count { it.isHindi })
        assertEquals(4, NavBarStyle.entries.size)
        assertTrue("Default grain must be 0%", starters.all { it.params.grain == 0f })
        assertTrue("Default paperTexture must be 0%", starters.all { it.params.paperTexture == 0f })
        assertEquals("v3_mega_001", starters.first().id)
    }

    @Test
    fun manifest_declaresZeroInternetPermission() {
        val manifest = File("src/main/AndroidManifest.xml")
        if (manifest.exists()) {
            val txt = manifest.readText()
            assertFalse("INTERNET permission must NOT exist!", txt.contains("android.permission.INTERNET"))
            assertFalse("ACCESS_NETWORK_STATE must NOT exist!", txt.contains("android.permission.ACCESS_NETWORK_STATE"))
        }
    }

    @Test
    fun astroMath_moonPhaseAndYearProgressValidBounds() {
        val knownNewMoon = AstroMath.moonPhase(LocalDate.of(2000, 1, 6))
        assertTrue(knownNewMoon.illumination < 0.05)

        val yp = AstroMath.yearProgress(LocalDate.of(2026, 12, 29))
        assertEquals(365, yp.totalDays)
        assertEquals(363, yp.dayOfYear)
        assertTrue(yp.percent in 99.0..100.0)

        val leap = AstroMath.yearProgress(LocalDate.of(2024, 12, 31))
        assertEquals(366, leap.totalDays)

        val noon = AstroMath.timeOfDayFactor(LocalTime.of(12, 0))
        assertTrue(noon in 0.4f..0.7f)
    }

    @Test
    fun autoCatchUpLogic_handlesOverdueAndDisabledSafely() {
        val t0 = 1_700_000_000_000L
        assertFalse(AutoCatchUpLogic.isOverdue(false, 0L, 1, t0))
        assertTrue(AutoCatchUpLogic.isOverdue(true, 0L, 2, t0))
        assertFalse(AutoCatchUpLogic.isOverdue(true, t0, 2, t0 + 3_500_000L)) // < 2h
        assertTrue(AutoCatchUpLogic.isOverdue(true, t0, 2, t0 + 7_200_000L)) // == 2h
        assertEquals(t0 + 10_800_000L, AutoCatchUpLogic.computeNextRun(t0, 3))
    }

    @Test
    fun backupManager_validRoundTripAndRejectsCorruption() {
        val rec = StarterRecipes.buildAll().first()
        val json = BackupManager.serialize(
            recipes = listOf(
                RecipeEntity(rec.id, rec.code, rec.engine.name, rec.title, SeedCodec.toJson(rec), true, true)
            ),
            collections = listOf(CollectionEntity("c1", "Calm")),
            collectionItems = emptyList(),
            history = emptyList(),
            prefs = UserPreferences(languageCode = "hi", autoIntervalHours = 4, autoEnabled = true)
        )
        val parsed = BackupManager.parseAndValidate(json)
        assertTrue(parsed is BackupParseResult.Success)
        val bundle = (parsed as BackupParseResult.Success).bundle
        assertEquals(1, bundle.recipes.size)
        assertEquals("hi", bundle.languageCode)
        assertEquals(4, bundle.autoIntervalHours)

        assertTrue(BackupManager.parseAndValidate("{broken json").let { it is BackupParseResult.Error })
        assertTrue(BackupManager.parseAndValidate("""{"format":"wrong","schemaVersion":1}""").let { it is BackupParseResult.Error })
    }

    @Test
    fun starterRecipes_haveUniqueIdsValidHexAndSafeBounds() {
        val starters = StarterRecipes.buildAll()
        val ids = starters.map { it.id }
        assertEquals("Duplicate starter IDs found!", ids.size, ids.toSet().size)
        val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")
        for (r in starters) {
            assertTrue("Empty id", r.id.isNotBlank())
            assertTrue("Palette too small for ${r.id}", r.palette.size >= 3)
            for (c in r.palette) {
                assertTrue("Invalid hex $c in ${r.id}", hexRegex.matches(c))
            }
            assertTrue("Invalid scale in ${r.id}", r.params.scale in 0.4f..3.0f)
            assertTrue("Invalid layers in ${r.id}", r.params.layers in 2..12)
            assertTrue("Invalid density in ${r.id}", r.params.density in 4..36)
            assertNotNull("JSON round-trip failed for ${r.id}", SeedCodec.fromJson(SeedCodec.toJson(r)))
        }
        assertEquals(16, starters.take(16).map { it.engine }.toSet().size)
    }

    @Test
    fun seedCodec_concurrentStressAcrossAll65Engines() {
        val errors = java.util.concurrent.CopyOnWriteArrayList<Throwable>()
        val threads = (1..8).map { tIdx ->
            Thread {
                try {
                    for (engIdx in EngineType.entries.indices) {
                        val engine = EngineType.entries[engIdx]
                        val rec = SeedCodec.recipeFromSeed(engine, tIdx * 1000L + engIdx)
                        val json = SeedCodec.toJson(rec)
                        val back = SeedCodec.fromJson(json)
                        if (back == null || back.engine != engine) {
                            throw AssertionError("Mismatch for $engine thread $tIdx")
                        }
                    }
                } catch (e: Throwable) {
                    errors.add(e)
                }
            }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        assertTrue("Concurrent errors: $errors", errors.isEmpty())
    }

    @Test
    fun navBarStyle_handlesLegacyValuesSafely() {
        assertEquals(NavBarStyle.EDGE_CUTOUT, NavBarStyle.fromStored("FLOATING_CUTOUT"))
        assertEquals(NavBarStyle.RAISED_HILL, NavBarStyle.fromStored("RAISED_HILL"))
        assertEquals(NavBarStyle.SQUIRCLE_RAIL, NavBarStyle.fromStored("SQUIRCLE_RAIL"))
        assertEquals(NavBarStyle.SPLIT_ORB, NavBarStyle.fromStored("SPLIT_ORB"))
    }
}
