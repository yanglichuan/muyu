package com.muyu.app.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

data class CatalogItem(
    val id: String,
    val name: String,
    val kind: String,
    val price: Int,
    val blurb: String,
    val rate: Int = 0
)

data class Wish(
    val id: String,
    val text: String,
    val at: Long,
    val done: Boolean
)

data class MuyuState(
    val merit: Long,
    val lifetime: Long,
    val knocks: Long,
    val bestCombo: Int,
    val crits: Int,
    val spent: Long,
    val rhythmPerfects: Int,
    val rhythmBest: Int,
    val createdAt: Long,
    val streakLast: String,
    val streakCount: Int,
    val signinClaimed: String,
    val dailyDate: String,
    val dailyMerit: Long,
    val dailyKnocks: Long,
    val history: Map<String, Long>,
    val unlocked: List<String>,
    val skin: String,
    val scene: String,
    val sound: String,
    val auto: String,
    val volume: Double,
    val haptic: Boolean,
    val particles: Boolean,
    val mute: Boolean,
    val wishes: List<Wish>,
    val achievements: List<String>,
    val combo: Int,
    val lastKnockAt: Long
)

data class AchievementUnlock(val id: String, val name: String, val desc: String)

data class KnockResult(
    val state: MuyuState,
    val gain: Int,
    val combo: Int,
    val crit: Boolean,
    val bell: Boolean,
    val achievements: List<AchievementUnlock>
)

data class ActionResult(
    val ok: Boolean,
    val reason: String = "",
    val state: MuyuState,
    val achievements: List<AchievementUnlock> = emptyList(),
    val itemName: String = "",
    val reward: Int = 0,
    val streak: Int = 0,
    val bless: Int = 0,
    val merit: Int = 0,
    val perfectRun: Boolean = false
)

data class SignInPreview(val available: Boolean, val streak: Int, val reward: Int)

data class RankInfo(val name: String, val next: Long?, val nextName: String?)

data class DayMerit(val date: String, val merit: Long)

private data class Rank(val min: Long, val name: String)

private data class AchievementDef(
    val id: String,
    val name: String,
    val desc: String,
    val test: (MuyuState) -> Boolean
)

object MuyuLogic {
    const val WISH_COST = 88
    const val COMBO_WINDOW = 700L
    const val BELL_EVERY = 108
    const val CRIT_CHANCE = 0.07

    val SKINS = listOf(
        CatalogItem("lacquer", "朱漆", "skin", 0, "殿里最常见的一身红。"),
        CatalogItem("gold", "赤金", "skin", 800, "供桌上的镀金，敲起来发暖光。"),
        CatalogItem("jade", "翠玉", "skin", 2000, "凉的，像雨后的庭院。"),
        CatalogItem("ink", "墨玉", "skin", 5000, "几乎隐进夜里，只留一道金线。"),
        CatalogItem("sakura", "樱木", "skin", 8000, "浅粉木纹，适合心情好的时候。"),
        CatalogItem("cyber", "霓虹", "skin", 15000, "庙还在，灯换成了今年的。")
    )

    val SCENES = listOf(
        CatalogItem("night", "夜殿", "scene", 0, "一盏灯，一轮月。"),
        CatalogItem("dawn", "晨钟", "scene", 600, "天没全亮，钟已经响过。"),
        CatalogItem("rain", "听雨", "scene", 1800, "檐水替你数拍子。"),
        CatalogItem("snow", "落雪", "scene", 3500, "雪把院子盖住，木鱼更清楚。"),
        CatalogItem("void", "空境", "scene", 9000, "什么都没有，只剩这一声。")
    )

    val SOUNDS = listOf(
        CatalogItem("wood", "木音", "sound", 0, "干脆的一下。"),
        CatalogItem("bell", "木鱼与磬", "sound", 1000, "敲完拖一点磬的尾音。"),
        CatalogItem("ether", "空灵", "sound", 4000, "更轻，像敲在雾上。")
    )

    val AUTOS = listOf(
        CatalogItem("novice", "小僧", "auto", 1200, "每秒两下，认真，不抢你的连击。", 2),
        CatalogItem("walker", "行者", "auto", 6000, "每秒四下，脚步很稳。", 4),
        CatalogItem("array", "木鱼阵", "auto", 20000, "每秒七下。你负责听。", 7)
    )

    val CATALOG = SKINS + SCENES + SOUNDS + AUTOS

    private val RANKS = listOf(
        Rank(0, "凡夫"),
        Rank(108, "居士"),
        Rank(1000, "沙弥"),
        Rank(5000, "比丘"),
        Rank(20000, "首座"),
        Rank(100000, "方丈"),
        Rank(1000000, "木鱼本鱼")
    )

    private val ACHIEVEMENTS = listOf(
        AchievementDef("first", "第一声", "敲响木鱼") { it.knocks >= 1 },
        AchievementDef("bai8", "百八", "累计敲满 108 下") { it.knocks >= 108 },
        AchievementDef("qian", "千敲", "累计敲满 1000 下") { it.knocks >= 1000 },
        AchievementDef("wan", "万法", "累计功德达到 10000") { it.lifetime >= 10000 },
        AchievementDef("combo10", "手熟", "连击达到 10") { it.bestCombo >= 10 },
        AchievementDef("combo50", "入定", "连击达到 50") { it.bestCombo >= 50 },
        AchievementDef("combo100", "无间", "连击达到 100") { it.bestCombo >= 100 },
        AchievementDef("crit10", "善哉", "打出 10 次暴击") { it.crits >= 10 },
        AchievementDef("wish1", "许愿", "写下第一个愿望") { it.wishes.isNotEmpty() },
        AchievementDef("fulfill", "还愿", "完成一个愿望") { state -> state.wishes.any { it.done } },
        AchievementDef("streak7", "七日香", "连续签到 7 天") { it.streakCount >= 7 },
        AchievementDef("rhythm", "圆满", "功课十六声全部完美") { it.rhythmPerfects >= 1 },
        AchievementDef("skin3", "三身", "拥有三款木鱼") { state ->
            state.unlocked.filter { id -> SKINS.any { it.id == id } }.toSet().size >= 3
        },
        AchievementDef("auto", "有人帮忙", "请到一位会敲的助手") { state ->
            AUTOS.any { it.id in state.unlocked }
        }
    )

    private val FREE_IDS = listOf("lacquer", "night", "wood")
    private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")

    fun achievementDefs(): List<AchievementUnlock> = ACHIEVEMENTS.map {
        AchievementUnlock(it.id, it.name, it.desc)
    }

    fun findItem(id: String): CatalogItem? = CATALOG.find { it.id == id }

    fun dayKey(ts: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(ts).atZone(zone).toLocalDate().toString()
    }

    fun prevDay(key: String): String = LocalDate.parse(key).minusDays(1).toString()

    fun recentKeys(now: Long, days: Int, zone: ZoneId = ZoneId.systemDefault()): List<String> {
        val keys = ArrayList<String>(days)
        var key = dayKey(now, zone)
        repeat(days) {
            keys += key
            key = prevDay(key)
        }
        return keys
    }

    fun series(history: Map<String, Long>, now: Long, days: Int = 14): List<DayMerit> {
        return recentKeys(now, days).asReversed().map { date -> DayMerit(date, history[date] ?: 0) }
    }

    fun rankOf(lifetime: Long): RankInfo {
        var current = RANKS.first()
        var next: Rank? = null
        for (index in RANKS.indices) {
            if (lifetime >= RANKS[index].min) {
                current = RANKS[index]
                next = RANKS.getOrNull(index + 1)
            }
        }
        return RankInfo(current.name, next?.min, next?.name)
    }

    fun daysSince(ts: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
        val start = Instant.ofEpochMilli(ts).atZone(zone).toLocalDate()
        val end = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return maxOf(1, ChronoUnit.DAYS.between(start, end).toInt() + 1)
    }

    fun formatNum(n: Long): String {
        if (n >= 100_000_000L) return trimNum(n / 100_000_000.0) + "亿"
        if (n >= 10_000_000L) return trimNum(n / 10_000.0) + "万"
        val shown = if (n > 0) n else 0L
        return java.text.NumberFormat.getIntegerInstance(Locale.CHINA).format(shown)
    }

    fun createState(now: Long = System.currentTimeMillis()): MuyuState {
        return MuyuState(
            merit = 0,
            lifetime = 0,
            knocks = 0,
            bestCombo = 0,
            crits = 0,
            spent = 0,
            rhythmPerfects = 0,
            rhythmBest = 0,
            createdAt = now,
            streakLast = "",
            streakCount = 0,
            signinClaimed = "",
            dailyDate = dayKey(now),
            dailyMerit = 0,
            dailyKnocks = 0,
            history = emptyMap(),
            unlocked = FREE_IDS,
            skin = "lacquer",
            scene = "night",
            sound = "wood",
            auto = "",
            volume = 0.75,
            haptic = true,
            particles = true,
            mute = false,
            wishes = emptyList(),
            achievements = emptyList(),
            combo = 0,
            lastKnockAt = 0
        )
    }

    fun load(raw: String?, now: Long = System.currentTimeMillis()): MuyuState {
        if (raw.isNullOrEmpty()) return createState(now)
        return try {
            sanitize(JSONObject(raw), now)
        } catch (_: Exception) {
            createState(now)
        }
    }

    fun save(state: MuyuState): String {
        val history = JSONObject()
        state.history.forEach { (key, value) -> history.put(key, value) }
        val wishes = JSONArray()
        state.wishes.forEach { wish ->
            wishes.put(
                JSONObject()
                    .put("id", wish.id)
                    .put("text", wish.text)
                    .put("at", wish.at)
                    .put("done", wish.done)
            )
        }
        return JSONObject()
            .put("v", 1)
            .put("merit", state.merit)
            .put("lifetime", state.lifetime)
            .put("knocks", state.knocks)
            .put("bestCombo", state.bestCombo)
            .put("crits", state.crits)
            .put("spent", state.spent)
            .put("rhythmPerfects", state.rhythmPerfects)
            .put("rhythmBest", state.rhythmBest)
            .put("createdAt", state.createdAt)
            .put("signinClaimed", state.signinClaimed)
            .put("streak", JSONObject().put("last", state.streakLast).put("count", state.streakCount))
            .put("daily", JSONObject().put("date", state.dailyDate).put("merit", state.dailyMerit).put("knocks", state.dailyKnocks))
            .put("history", history)
            .put("unlocked", JSONArray(state.unlocked))
            .put("equipped", JSONObject().put("skin", state.skin).put("scene", state.scene).put("sound", state.sound).put("auto", state.auto))
            .put("settings", JSONObject().put("volume", state.volume).put("haptic", state.haptic).put("particles", state.particles).put("mute", state.mute))
            .put("wishes", wishes)
            .put("achievements", JSONArray(state.achievements))
            .toString()
    }

    fun applyKnock(
        state: MuyuState,
        kind: String = "manual",
        now: Long = System.currentTimeMillis(),
        rng: () -> Double = { Math.random() }
    ): KnockResult {
        var next = ensureDaily(state, now)
        var combo = next.combo
        var crit = false
        var gain = 1
        if (kind == "manual") {
            val chained = next.combo > 0 && now >= next.lastKnockAt && now - next.lastKnockAt <= COMBO_WINDOW
            combo = if (chained) next.combo + 1 else 1
            next = next.copy(
                combo = combo,
                lastKnockAt = now,
                bestCombo = maxOf(next.bestCombo, combo)
            )
            gain = 1 + min(9, (combo - 1) / 10)
            crit = rng() < CRIT_CHANCE
            if (crit) {
                gain *= 3
                next = next.copy(crits = next.crits + 1)
            }
        }
        next = next.copy(knocks = next.knocks + 1, dailyKnocks = next.dailyKnocks + 1)
        var bell = false
        if (next.knocks % BELL_EVERY == 0L) {
            gain += 18
            bell = true
        }
        next = credit(next, gain.toLong(), now)
        val (withAchievements, fresh) = collect(next)
        return KnockResult(
            state = withAchievements,
            gain = gain,
            combo = if (kind == "manual") combo else withAchievements.combo,
            crit = crit,
            bell = bell,
            achievements = fresh
        )
    }

    fun buy(state: MuyuState, id: String): ActionResult {
        val item = findItem(id) ?: return fail("没有这件东西", state)
        if (id in state.unlocked) return fail("已经有了", state)
        if (state.merit < item.price) return fail("功德不够", state)
        val next = state.copy(
            merit = state.merit - item.price,
            spent = state.spent + item.price,
            unlocked = state.unlocked + id
        )
        val (updated, fresh) = collect(next)
        return ActionResult(ok = true, state = updated, achievements = fresh, itemName = item.name)
    }

    fun equip(state: MuyuState, id: String): ActionResult {
        val item = findItem(id) ?: return fail("没有这件东西", state)
        if (id !in state.unlocked) return fail("还没请到", state)
        val next = when (item.kind) {
            "skin" -> state.copy(skin = id)
            "scene" -> state.copy(scene = id)
            "sound" -> state.copy(sound = id)
            "auto" -> state.copy(auto = if (state.auto == id) "" else id)
            else -> state
        }
        return ActionResult(ok = true, state = next, itemName = item.name)
    }

    fun isEquipped(state: MuyuState, item: CatalogItem): Boolean {
        return when (item.kind) {
            "skin" -> state.skin == item.id
            "scene" -> state.scene == item.id
            "sound" -> state.sound == item.id
            "auto" -> state.auto == item.id
            else -> false
        }
    }

    fun signinPreview(state: MuyuState, now: Long = System.currentTimeMillis()): SignInPreview {
        val today = dayKey(now)
        if (state.signinClaimed == today) {
            return SignInPreview(available = false, streak = state.streakCount, reward = 0)
        }
        val streak = if (state.streakLast == prevDay(today)) state.streakCount + 1 else 1
        return SignInPreview(available = true, streak = streak, reward = min(108, 8 + streak * 8))
    }

    fun claimSignin(state: MuyuState, now: Long = System.currentTimeMillis()): ActionResult {
        val preview = signinPreview(state, now)
        if (!preview.available) return fail("今日已领", state)
        val credited = credit(
            state.copy(streakLast = dayKey(now), streakCount = preview.streak, signinClaimed = dayKey(now)),
            preview.reward.toLong(),
            now
        )
        val (updated, fresh) = collect(credited)
        return ActionResult(
            ok = true,
            state = updated,
            achievements = fresh,
            reward = preview.reward,
            streak = preview.streak
        )
    }

    fun addWish(state: MuyuState, text: String, now: Long = System.currentTimeMillis()): ActionResult {
        val clean = text.trim().replace(Regex("\\s+"), " ").take(40)
        if (clean.isEmpty()) return fail("愿望是空的", state)
        if (state.wishes.size >= 30) return fail("愿望太多，先还几个", state)
        if (state.merit < WISH_COST) return fail("功德不够", state)
        val wish = Wish(
            id = "$now-${(Math.random() * 1_000_000).toInt()}",
            text = clean,
            at = now,
            done = false
        )
        val next = state.copy(
            merit = state.merit - WISH_COST,
            spent = state.spent + WISH_COST,
            wishes = listOf(wish) + state.wishes
        )
        val (updated, fresh) = collect(next)
        return ActionResult(ok = true, state = updated, achievements = fresh)
    }

    fun fulfillWish(state: MuyuState, id: String, now: Long = System.currentTimeMillis()): ActionResult {
        val index = state.wishes.indexOfFirst { it.id == id }
        if (index < 0) return fail("找不到这个愿望", state)
        val wish = state.wishes[index]
        if (wish.done) return fail("已经还过了", state)
        val wishes = state.wishes.toMutableList()
        wishes[index] = wish.copy(done = true)
        val credited = credit(state.copy(wishes = wishes), 18, now)
        val (updated, fresh) = collect(credited)
        return ActionResult(ok = true, state = updated, achievements = fresh, bless = 18)
    }

    fun judgeHit(offsetMs: Double): String {
        if (!offsetMs.isFinite()) return "miss"
        val delta = abs(offsetMs)
        return when {
            delta <= 60.0 -> "perfect"
            delta <= 130.0 -> "good"
            else -> "miss"
        }
    }

    fun applyRhythm(
        state: MuyuState,
        perfect: Int,
        good: Int,
        miss: Int,
        total: Int,
        now: Long = System.currentTimeMillis()
    ): ActionResult {
        val perfectCount = positive(perfect)
        val goodCount = positive(good)
        val missCount = positive(miss)
        val totalCount = positive(total)
        if (totalCount <= 0 || totalCount > 64 || perfectCount + goodCount + missCount != totalCount) {
            return fail("这局不算", state)
        }
        val perfectRun = perfectCount == totalCount
        val reward = perfectCount * 3 + goodCount + if (perfectRun) 48 else 0
        var next = credit(state, reward.toLong(), now)
        val score = perfectCount * 2 + goodCount
        if (score > next.rhythmBest) next = next.copy(rhythmBest = score)
        if (perfectRun) next = next.copy(rhythmPerfects = next.rhythmPerfects + 1)
        val (updated, fresh) = collect(next)
        return ActionResult(
            ok = true,
            state = updated,
            achievements = fresh,
            merit = reward,
            perfectRun = perfectRun
        )
    }

    fun patchSettings(
        state: MuyuState,
        volume: Double? = null,
        haptic: Boolean? = null,
        particles: Boolean? = null,
        mute: Boolean? = null
    ): MuyuState {
        return state.copy(
            volume = if (volume != null) clamp(volume, 0.0, 1.0, state.volume) else state.volume,
            haptic = haptic ?: state.haptic,
            particles = particles ?: state.particles,
            mute = mute ?: state.mute
        )
    }

    fun bellRemain(knocks: Long): Int {
        val safe = if (knocks > 0) knocks else 0L
        val mod = safe % BELL_EVERY
        return if (mod == 0L) BELL_EVERY else (BELL_EVERY - mod).toInt()
    }

    private fun sanitize(raw: JSONObject, now: Long): MuyuState {
        val base = createState(now)
        val unlocked = cleanIds(raw.optJSONArray("unlocked")).toMutableList()
        for (id in FREE_IDS) {
            if (id !in unlocked) unlocked += id
        }
        val equipped = raw.optJSONObject("equipped")
        val settings = raw.optJSONObject("settings")
        val streak = raw.optJSONObject("streak")
        val wishes = cleanWishes(raw.optJSONArray("wishes"), now)
        val state = base.copy(
            merit = positiveLong(raw.opt("merit")),
            lifetime = positiveLong(raw.opt("lifetime")),
            knocks = positiveLong(raw.opt("knocks")),
            bestCombo = positiveLong(raw.opt("bestCombo")).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            crits = positiveLong(raw.opt("crits")).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            spent = positiveLong(raw.opt("spent")),
            rhythmPerfects = positiveLong(raw.opt("rhythmPerfects")).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            rhythmBest = positiveLong(raw.opt("rhythmBest")).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            createdAt = finiteLong(raw.opt("createdAt"), now),
            signinClaimed = raw.optString("signinClaimed", ""),
            streakLast = streak?.optString("last", "") ?: "",
            streakCount = positiveLong(streak?.opt("count")).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
            unlocked = unlocked,
            achievements = unique(
                jsonStrings(raw.optJSONArray("achievements")).filter { id -> ACHIEVEMENTS.any { it.id == id } }
            ),
            wishes = wishes,
            history = cleanHistory(raw.optJSONObject("history")),
            volume = if (settings == null || !settings.has("volume")) {
                0.75
            } else {
                clamp(settings.optDouble("volume", Double.NaN), 0.0, 1.0, 0.75)
            },
            haptic = if (settings == null || !settings.has("haptic")) true else settings.optBoolean("haptic", true),
            particles = if (settings == null || !settings.has("particles")) true else settings.optBoolean("particles", true),
            mute = settings?.optBoolean("mute", false) == true,
            skin = ownedKind(unlocked, equipped?.optString("skin"), "skin").ifEmpty { "lacquer" },
            scene = ownedKind(unlocked, equipped?.optString("scene"), "scene").ifEmpty { "night" },
            sound = ownedKind(unlocked, equipped?.optString("sound"), "sound").ifEmpty { "wood" },
            auto = ownedKind(unlocked, equipped?.optString("auto"), "auto"),
            combo = 0,
            lastKnockAt = 0
        )
        val rolled = rollDaily(state, raw.optJSONObject("daily"), now)
        val clamped = if (rolled.merit > rolled.lifetime) rolled.copy(merit = rolled.lifetime) else rolled
        return collect(clamped).first
    }

    private fun rollDaily(state: MuyuState, daily: JSONObject?, now: Long): MuyuState {
        val today = dayKey(now)
        if (daily != null && daily.optString("date") == today) {
            return state.copy(
                dailyDate = today,
                dailyMerit = positiveLong(daily.opt("merit")),
                dailyKnocks = positiveLong(daily.opt("knocks"))
            )
        }
        return state.copy(dailyDate = today, dailyMerit = 0, dailyKnocks = 0)
    }

    private fun credit(state: MuyuState, amount: Long, now: Long): MuyuState {
        val gain = if (amount > 0) amount else 0L
        val ready = ensureDaily(state, now)
        val history = ready.history.toMutableMap()
        history[ready.dailyDate] = (history[ready.dailyDate] ?: 0L) + gain
        return ready.copy(
            merit = ready.merit + gain,
            lifetime = ready.lifetime + gain,
            dailyMerit = ready.dailyMerit + gain,
            history = trimHistory(history, now)
        )
    }

    private fun ensureDaily(state: MuyuState, now: Long): MuyuState {
        val today = dayKey(now)
        if (state.dailyDate == today) return state
        return state.copy(dailyDate = today, dailyMerit = 0, dailyKnocks = 0)
    }

    private fun trimHistory(history: Map<String, Long>, now: Long): Map<String, Long> {
        val keep = recentKeys(now, 120).toSet()
        return history.filterKeys { it in keep }
    }

    private fun collect(state: MuyuState): Pair<MuyuState, List<AchievementUnlock>> {
        val ids = state.achievements.toMutableList()
        val fresh = mutableListOf<AchievementUnlock>()
        for (item in ACHIEVEMENTS) {
            if (item.id in ids) continue
            if (item.test(state)) {
                ids += item.id
                fresh += AchievementUnlock(item.id, item.name, item.desc)
            }
        }
        return state.copy(achievements = ids) to fresh
    }

    private fun fail(reason: String, state: MuyuState) = ActionResult(ok = false, reason = reason, state = state)

    private fun positive(value: Int): Int = if (value > 0) value else 0

    private fun positiveLong(value: Any?): Long {
        val number = when (value) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull() ?: return 0L
            else -> return 0L
        }
        if (!number.isFinite()) return 0L
        val floored = floor(number).toLong()
        return if (floored > 0) floored else 0L
    }

    private fun finiteLong(value: Any?, fallback: Long): Long {
        val number = when (value) {
            null, JSONObject.NULL -> return fallback
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull() ?: return fallback
            else -> return fallback
        }
        return if (number.isFinite()) number.toLong() else fallback
    }

    private fun clamp(value: Double, min: Double, max: Double, fallback: Double): Double {
        if (!value.isFinite()) return fallback
        return value.coerceIn(min, max)
    }

    private fun trimNum(n: Double): String {
        return String.format(Locale.US, "%.2f", n)
            .replace(Regex("""\.00$"""), "")
            .replace(Regex("""(\.[0-9])0$"""), "$1")
    }

    private fun cleanIds(array: JSONArray?): List<String> {
        if (array == null) return FREE_IDS
        return unique(
            buildList {
                for (index in 0 until array.length()) {
                    val id = array.opt(index) as? String ?: continue
                    if (CATALOG.any { it.id == id }) add(id)
                }
            }
        )
    }

    private fun unique(list: List<String>): List<String> {
        val out = ArrayList<String>(list.size)
        for (id in list) {
            if (id !in out) out += id
        }
        return out
    }

    private fun jsonStrings(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val value = array.opt(index)
                if (value is String) add(value)
            }
        }
    }

    private fun cleanWishes(array: JSONArray?, now: Long): List<Wish> {
        if (array == null) return emptyList()
        val wishes = mutableListOf<Wish>()
        val limit = min(30, array.length())
        for (index in 0 until limit) {
            val item = array.opt(index)
            if (item is JSONObject) cleanWish(item, now)?.let { wishes += it }
        }
        return wishes
    }

    private fun cleanWish(wish: JSONObject, now: Long): Wish? {
        val text = wish.optString("text", "").trim().take(40)
        if (text.isEmpty()) return null
        val rawId = wish.optString("id", "").trim()
        val id = rawId.ifEmpty { "wish-${text.length}-${text[0].code}" }
        return Wish(
            id = id,
            text = text,
            at = finiteLong(wish.opt("at"), now),
            done = wish.optBoolean("done", false)
        )
    }

    private fun cleanHistory(history: JSONObject?): Map<String, Long> {
        if (history == null) return emptyMap()
        val out = linkedMapOf<String, Long>()
        val keys = history.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (!DATE.matches(key)) continue
            out[key] = positiveLong(history.opt(key))
        }
        return out
    }

    private fun ownedKind(unlocked: List<String>, id: String?, kind: String): String {
        if (id.isNullOrBlank()) return ""
        val item = CATALOG.find { it.id == id && it.kind == kind } ?: return ""
        if (item.id !in unlocked) return ""
        return item.id
    }
}
