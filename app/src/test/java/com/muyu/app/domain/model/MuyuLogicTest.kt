package com.muyu.app.domain.model

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class MuyuLogicTest {
    private val zone: ZoneId = ZoneId.systemDefault()

    private fun noon(year: Int, month: Int, day: Int, hour: Int = 12): Long {
        return LocalDate.of(year, month, day).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()
    }

    private fun nextNoon(millis: Long): Long {
        val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate().plusDays(1)
        return date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    }

    private val quiet: () -> Double = { 0.99 }

    @Test
    fun manualKnockHandlesComboCritAndBell() {
        val t0 = noon(2026, 6, 1)
        val state = MuyuLogic.createState(t0)
        val first = MuyuLogic.applyKnock(state, now = t0, rng = quiet)
        assertEquals(0, state.knocks)
        assertEquals(1, first.combo)
        assertEquals(1, first.gain)
        assertFalse(first.crit)
        assertEquals(1, first.state.lifetime)

        var result = first
        for (index in 0 until 10) {
            result = MuyuLogic.applyKnock(result.state, now = t0 + (index + 1) * 100, rng = quiet)
        }
        assertEquals(11, result.combo)
        assertEquals(2, result.gain)
        assertEquals(11, result.state.bestCombo)

        val broken = MuyuLogic.applyKnock(result.state, now = t0 + 10 * 100 + 701, rng = quiet)
        assertEquals(1, broken.combo)
        assertEquals(1, broken.gain)

        val crit = MuyuLogic.applyKnock(MuyuLogic.createState(t0), now = t0, rng = { 0.0 })
        assertTrue(crit.crit)
        assertEquals(3, crit.gain)
        assertEquals(1, crit.state.crits)

        val bell = MuyuLogic.applyKnock(MuyuLogic.createState(t0).copy(knocks = 107), now = t0, rng = { 0.0 })
        assertTrue(bell.bell)
        assertEquals(108, bell.state.knocks)
        assertEquals(21, bell.gain)
        assertTrue(bell.achievements.any { it.id == "bai8" })
    }

    @Test
    fun autoKnockDoesNotBreakCombo() {
        val t0 = noon(2026, 6, 2)
        var state = MuyuLogic.applyKnock(MuyuLogic.createState(t0), now = t0, rng = quiet).state
        state = MuyuLogic.applyKnock(state, now = t0 + 200, rng = quiet).state
        assertEquals(2, state.combo)
        val auto = MuyuLogic.applyKnock(state, kind = "auto", now = t0 + 250, rng = { 0.0 })
        assertEquals(2, auto.state.combo)
        assertEquals(t0 + 200, auto.state.lastKnockAt)
        assertFalse(auto.crit)
        assertEquals(1, auto.gain)
    }

    @Test
    fun shopRejectsOverspendAndTogglesAuto() {
        val t0 = noon(2026, 6, 3)
        var state = MuyuLogic.createState(t0)
        repeat(800) { index ->
            state = MuyuLogic.applyKnock(state, now = t0 + index * 20L, rng = quiet).state
        }
        assertTrue(state.merit >= 800)
        val poor = MuyuLogic.buy(MuyuLogic.createState(t0), "gold")
        assertFalse(poor.ok)
        val bought = MuyuLogic.buy(state, "gold")
        assertTrue(bought.ok)
        assertEquals(state.merit - 800, bought.state.merit)
        assertTrue(bought.state.merit >= 0)
        assertFalse(MuyuLogic.buy(bought.state, "gold").ok)
        assertEquals("gold", MuyuLogic.equip(bought.state, "gold").state.skin)
        val hired = MuyuLogic.buy(bought.state, "novice")
        assertTrue(hired.ok)
        val on = MuyuLogic.equip(hired.state, "novice")
        assertEquals("novice", on.state.auto)
        val off = MuyuLogic.equip(on.state, "novice")
        assertTrue(off.ok)
        assertEquals("", off.state.auto)
    }

    @Test
    fun signInStreakSkipsAndBlocksSameDay() {
        var state = MuyuLogic.createState(noon(2026, 1, 1))
        var cursor = noon(2026, 1, 1)
        var last = cursor
        for (index in 0 until 7) {
            val result = MuyuLogic.claimSignin(state, cursor)
            assertTrue(result.ok)
            assertEquals(index + 1, result.streak)
            state = result.state
            last = cursor
            cursor = nextNoon(cursor)
        }
        assertTrue(state.achievements.contains("streak7"))
        assertFalse(MuyuLogic.claimSignin(state, last).ok)
        val skipped = MuyuLogic.claimSignin(state, noon(2026, 1, 10))
        assertEquals(1, skipped.streak)
        val preview = MuyuLogic.signinPreview(state, noon(2026, 1, 8))
        assertTrue(preview.available)
        assertEquals(8, preview.streak)
        assertEquals(8 + 8 * 8, preview.reward)
    }

    @Test
    fun wishesChargeOnceAndCapAtThirty() {
        val t0 = noon(2026, 6, 4)
        var state = MuyuLogic.createState(t0)
        repeat(MuyuLogic.WISH_COST) { index ->
            state = MuyuLogic.applyKnock(state, now = t0 + index, rng = quiet).state
        }
        assertFalse(MuyuLogic.addWish(state, "   ", t0).ok)
        val made = MuyuLogic.addWish(state, "  今晚早点睡  ", t0)
        assertTrue(made.ok)
        assertEquals("今晚早点睡", made.state.wishes[0].text)
        assertEquals(state.merit - MuyuLogic.WISH_COST, made.state.merit)
        assertTrue(made.achievements.any { it.id == "wish1" })
        val done = MuyuLogic.fulfillWish(made.state, made.state.wishes[0].id, t0)
        assertTrue(done.ok)
        assertEquals(18, done.bless)
        assertFalse(MuyuLogic.fulfillWish(done.state, made.state.wishes[0].id, t0).ok)
        assertFalse(MuyuLogic.fulfillWish(done.state, "missing", t0).ok)

        var full = done.state
        for (index in 0 until 40) {
            val result = MuyuLogic.addWish(full.copy(merit = 1000), "愿$index", t0 + index)
            if (!result.ok) {
                assertEquals("愿望太多，先还几个", result.reason)
                break
            }
            full = result.state
        }
        assertEquals(30, full.wishes.size)
    }

    @Test
    fun rhythmJudgesWindowsAndPerfectBonus() {
        assertEquals("perfect", MuyuLogic.judgeHit(60.0))
        assertEquals("perfect", MuyuLogic.judgeHit(-60.0))
        assertEquals("good", MuyuLogic.judgeHit(61.0))
        assertEquals("good", MuyuLogic.judgeHit(130.0))
        assertEquals("miss", MuyuLogic.judgeHit(131.0))
        assertEquals("miss", MuyuLogic.judgeHit(Double.NaN))
        val state = MuyuLogic.createState(noon(2026, 6, 5))
        assertFalse(MuyuLogic.applyRhythm(state, perfect = 1, good = 0, miss = 0, total = 2).ok)
        val clear = MuyuLogic.applyRhythm(state, perfect = 16, good = 0, miss = 0, total = 16)
        assertEquals(96, clear.merit)
        assertTrue(clear.perfectRun)
        assertEquals(1, clear.state.rhythmPerfects)
        val mixed = MuyuLogic.applyRhythm(state, perfect = 1, good = 1, miss = 0, total = 2)
        assertEquals(4, mixed.merit)
        assertEquals(3, mixed.state.rhythmBest)
    }

    @Test
    fun corruptSaveBecomesPlayable() {
        assertEquals(0, MuyuLogic.load("{").knocks)
        assertEquals(0, MuyuLogic.load("").lifetime)
        val now = noon(2026, 6, 6)
        val raw = JSONObject()
            .put("merit", -20)
            .put("lifetime", 5000)
            .put("knocks", 1000.8)
            .put("unlocked", org.json.JSONArray(listOf("lacquer", "lacquer", "nope", "gold")))
            .put(
                "equipped",
                JSONObject().put("skin", "void").put("scene", "gold").put("sound", "bell").put("auto", "array")
            )
            .put(
                "wishes",
                org.json.JSONArray()
                    .put(JSONObject().put("text", "  还在  ").put("done", true))
                    .put(JSONObject().put("text", ""))
                    .put("bad")
            )
            .put("achievements", org.json.JSONArray(listOf("first", "first", "nope")))
            .put("settings", JSONObject().put("volume", 9).put("mute", true))
            .put("history", JSONObject().put("bad", 4).put("2026-06-06", 12))
            .put("daily", JSONObject().put("date", "1999-01-01").put("merit", 50).put("knocks", 3))
            .toString()
        val state = MuyuLogic.load(raw, now)
        assertEquals(0, state.merit)
        assertEquals(5000, state.lifetime)
        assertEquals(1000, state.knocks)
        assertEquals(1, state.unlocked.count { it == "lacquer" })
        assertEquals("lacquer", state.skin)
        assertEquals("night", state.scene)
        assertEquals("wood", state.sound)
        assertEquals("", state.auto)
        assertEquals(1, state.wishes.size)
        assertEquals("还在", state.wishes[0].text)
        assertEquals(1, state.achievements.count { it == "first" })
        assertEquals(1.0, state.volume, 0.0)
        assertTrue(state.mute)
        assertNull(state.history["bad"])
        assertEquals("2026-06-06", state.dailyDate)
        assertEquals(0, state.dailyMerit)
        assertTrue(state.achievements.contains("qian"))
    }

    @Test
    fun rankNumbersBellAndFortnight() {
        assertEquals("凡夫", MuyuLogic.rankOf(107).name)
        assertEquals("居士", MuyuLogic.rankOf(108).name)
        assertEquals("方丈", MuyuLogic.rankOf(999999).name)
        assertEquals("木鱼本鱼", MuyuLogic.rankOf(1000000).name)
        assertEquals("108", MuyuLogic.formatNum(108))
        assertEquals("1000万", MuyuLogic.formatNum(10_000_000))
        assertEquals(108, MuyuLogic.bellRemain(0))
        assertEquals(1, MuyuLogic.bellRemain(107))
        assertEquals(108, MuyuLogic.bellRemain(108))
        val now = noon(2026, 6, 18)
        val rows = MuyuLogic.series(mapOf("2026-06-18" to 5), now, 14)
        assertEquals(14, rows.size)
        assertEquals("2026-06-18", rows.last().date)
        assertEquals(5, rows.last().merit)
        assertEquals(1, MuyuLogic.daysSince(now, now))
        val patched = MuyuLogic.patchSettings(MuyuLogic.createState(now), volume = Double.NaN, haptic = false)
        assertEquals(0.75, patched.volume, 0.0)
        assertFalse(patched.haptic)
    }

    @Test
    fun saveRoundTripKeepsTheLedger() {
        val t0 = noon(2026, 6, 7)
        var state = MuyuLogic.createState(t0)
        repeat(100) { index ->
            state = MuyuLogic.applyKnock(state, now = t0 + index, rng = quiet).state
        }
        state = MuyuLogic.addWish(state, "平安", t0).state
        val loaded = MuyuLogic.load(MuyuLogic.save(state), t0)
        assertEquals(state.merit, loaded.merit)
        assertEquals(state.lifetime, loaded.lifetime)
        assertEquals(state.knocks, loaded.knocks)
        assertEquals("平安", loaded.wishes.first().text)
        assertEquals(0, loaded.combo)
    }
}
