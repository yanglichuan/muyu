export const STORAGE_KEY = "muyu.save.v1";
export const WISH_COST = 88;
export const COMBO_WINDOW = 700;
export const BELL_EVERY = 108;
export const CRIT_CHANCE = 0.07;

export const SKINS = [
  { id: "lacquer", name: "朱漆", kind: "skin", price: 0, blurb: "殿里最常见的一身红。" },
  { id: "gold", name: "赤金", kind: "skin", price: 800, blurb: "供桌上的镀金，敲起来发暖光。" },
  { id: "jade", name: "翠玉", kind: "skin", price: 2000, blurb: "凉的，像雨后的庭院。" },
  { id: "ink", name: "墨玉", kind: "skin", price: 5000, blurb: "几乎隐进夜里，只留一道金线。" },
  { id: "sakura", name: "樱木", kind: "skin", price: 8000, blurb: "浅粉木纹，适合心情好的时候。" },
  { id: "cyber", name: "霓虹", kind: "skin", price: 15000, blurb: "庙还在，灯换成了今年的。" },
];

export const SCENES = [
  { id: "night", name: "夜殿", kind: "scene", price: 0, blurb: "一盏灯，一轮月。" },
  { id: "dawn", name: "晨钟", kind: "scene", price: 600, blurb: "天没全亮，钟已经响过。" },
  { id: "rain", name: "听雨", kind: "scene", price: 1800, blurb: "檐水替你数拍子。" },
  { id: "snow", name: "落雪", kind: "scene", price: 3500, blurb: "雪把院子盖住，木鱼更清楚。" },
  { id: "void", name: "空境", kind: "scene", price: 9000, blurb: "什么都没有，只剩这一声。" },
];

export const SOUNDS = [
  { id: "wood", name: "木音", kind: "sound", price: 0, blurb: "干脆的一下。" },
  { id: "bell", name: "木鱼与磬", kind: "sound", price: 1000, blurb: "敲完拖一点磬的尾音。" },
  { id: "ether", name: "空灵", kind: "sound", price: 4000, blurb: "更轻，像敲在雾上。" },
];

export const AUTOS = [
  { id: "novice", name: "小僧", kind: "auto", price: 1200, rate: 2, blurb: "每秒两下，认真，不抢你的连击。" },
  { id: "walker", name: "行者", kind: "auto", price: 6000, rate: 4, blurb: "每秒四下，脚步很稳。" },
  { id: "array", name: "木鱼阵", kind: "auto", price: 20000, rate: 7, blurb: "每秒七下。你负责听。" },
];

export const CATALOG = [...SKINS, ...SCENES, ...SOUNDS, ...AUTOS];

export const RANKS = [
  { min: 0, name: "凡夫" },
  { min: 108, name: "居士" },
  { min: 1000, name: "沙弥" },
  { min: 5000, name: "比丘" },
  { min: 20000, name: "首座" },
  { min: 100000, name: "方丈" },
  { min: 1000000, name: "木鱼本鱼" },
];

export const ACHIEVEMENTS = [
  { id: "first", name: "第一声", desc: "敲响木鱼", test: (s) => s.knocks >= 1 },
  { id: "bai8", name: "百八", desc: "累计敲满 108 下", test: (s) => s.knocks >= 108 },
  { id: "qian", name: "千敲", desc: "累计敲满 1000 下", test: (s) => s.knocks >= 1000 },
  { id: "wan", name: "万法", desc: "累计功德达到 10000", test: (s) => s.lifetime >= 10000 },
  { id: "combo10", name: "手熟", desc: "连击达到 10", test: (s) => s.bestCombo >= 10 },
  { id: "combo50", name: "入定", desc: "连击达到 50", test: (s) => s.bestCombo >= 50 },
  { id: "combo100", name: "无间", desc: "连击达到 100", test: (s) => s.bestCombo >= 100 },
  { id: "crit10", name: "善哉", desc: "打出 10 次暴击", test: (s) => s.crits >= 10 },
  { id: "wish1", name: "许愿", desc: "写下第一个愿望", test: (s) => s.wishes.length >= 1 },
  { id: "fulfill", name: "还愿", desc: "完成一个愿望", test: (s) => s.wishes.some((w) => w.done) },
  { id: "streak7", name: "七日香", desc: "连续签到 7 天", test: (s) => s.streak.count >= 7 },
  { id: "rhythm", name: "圆满", desc: "功课十六声全部完美", test: (s) => s.rhythmPerfects >= 1 },
  {
    id: "skin3",
    name: "三身",
    desc: "拥有三款木鱼",
    test: (s) => new Set(s.unlocked.filter((id) => SKINS.some((skin) => skin.id === id))).size >= 3,
  },
  {
    id: "auto",
    name: "有人帮忙",
    desc: "请到一位会敲的助手",
    test: (s) => AUTOS.some((item) => s.unlocked.includes(item.id)),
  },
];

const FREE_IDS = ["lacquer", "night", "wood"];

export function dayKey(ts) {
  const d = new Date(ts);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function prevDay(key) {
  const [y, m, d] = key.split("-").map(Number);
  const dt = new Date(y, m - 1, d);
  dt.setDate(dt.getDate() - 1);
  return dayKey(dt.getTime());
}

export function recentKeys(now, days) {
  const keys = [];
  let key = dayKey(now);
  for (let i = 0; i < days; i += 1) {
    keys.push(key);
    key = prevDay(key);
  }
  return keys;
}

export function series(history, now, days = 14) {
  return recentKeys(now, days)
    .reverse()
    .map((date) => ({ date, merit: history?.[date] || 0 }));
}

export function rankOf(lifetime) {
  let current = RANKS[0];
  let next = null;
  for (let i = 0; i < RANKS.length; i += 1) {
    if (lifetime >= RANKS[i].min) {
      current = RANKS[i];
      next = RANKS[i + 1] || null;
    }
  }
  return {
    name: current.name,
    next: next ? next.min : null,
    nextName: next ? next.name : null,
  };
}

export function daysSince(ts, now) {
  const start = new Date(ts);
  start.setHours(0, 0, 0, 0);
  const end = new Date(now);
  end.setHours(0, 0, 0, 0);
  return Math.max(1, Math.round((end.getTime() - start.getTime()) / 86400000) + 1);
}

export function formatNum(n) {
  const v = Math.floor(Number.isFinite(n) ? n : 0);
  if (v >= 100000000) return `${trimNum(v / 100000000)}亿`;
  if (v >= 10000000) return `${trimNum(v / 10000)}万`;
  return new Intl.NumberFormat("zh-CN").format(Math.max(0, v));
}

function trimNum(n) {
  return n.toFixed(2).replace(/\.00$/, "").replace(/(\.\d)0$/, "$1");
}

export function createState(now = Date.now()) {
  return {
    v: 1,
    merit: 0,
    lifetime: 0,
    knocks: 0,
    bestCombo: 0,
    crits: 0,
    spent: 0,
    rhythmPerfects: 0,
    rhythmBest: 0,
    createdAt: now,
    streak: { last: "", count: 0 },
    signinClaimed: "",
    daily: { date: dayKey(now), merit: 0, knocks: 0 },
    history: {},
    unlocked: [...FREE_IDS],
    equipped: { skin: "lacquer", scene: "night", sound: "wood", auto: "" },
    settings: { volume: 0.75, haptic: true, particles: true, mute: false },
    wishes: [],
    achievements: [],
    combo: 0,
    lastKnockAt: 0,
  };
}

export function load(raw, now = Date.now()) {
  if (typeof raw !== "string" || raw.length === 0) return createState(now);
  try {
    return sanitize(JSON.parse(raw), now);
  } catch {
    return createState(now);
  }
}

export function sanitize(raw, now = Date.now()) {
  const base = createState(now);
  if (!raw || typeof raw !== "object") return base;
  const state = {
    ...base,
    merit: int(raw.merit),
    lifetime: int(raw.lifetime),
    knocks: int(raw.knocks),
    bestCombo: int(raw.bestCombo),
    crits: int(raw.crits),
    spent: int(raw.spent),
    rhythmPerfects: int(raw.rhythmPerfects),
    rhythmBest: int(raw.rhythmBest),
    createdAt: Number.isFinite(raw.createdAt) ? raw.createdAt : now,
    signinClaimed: typeof raw.signinClaimed === "string" ? raw.signinClaimed : "",
    streak: {
      last: typeof raw.streak?.last === "string" ? raw.streak.last : "",
      count: int(raw.streak?.count),
    },
    unlocked: cleanIds(raw.unlocked),
    achievements: Array.isArray(raw.achievements)
      ? unique(raw.achievements.filter((id) => ACHIEVEMENTS.some((item) => item.id === id)))
      : [],
    wishes: Array.isArray(raw.wishes)
      ? raw.wishes.slice(0, 30).map(cleanWish).filter(Boolean)
      : [],
    history: cleanHistory(raw.history),
    settings: {
      volume: clamp(Number(raw.settings?.volume), 0, 1, 0.75),
      haptic: raw.settings?.haptic !== false,
      particles: raw.settings?.particles !== false,
      mute: raw.settings?.mute === true,
    },
    combo: 0,
    lastKnockAt: 0,
  };
  for (const id of FREE_IDS) {
    if (!state.unlocked.includes(id)) state.unlocked.push(id);
  }
  const eq = raw.equipped || {};
  state.equipped = {
    skin: ownedKind(state, eq.skin, "skin") || "lacquer",
    scene: ownedKind(state, eq.scene, "scene") || "night",
    sound: ownedKind(state, eq.sound, "sound") || "wood",
    auto: ownedKind(state, eq.auto, "auto") || "",
  };
  state.daily = rollDaily(raw.daily, now);
  if (state.merit > state.lifetime) state.merit = state.lifetime;
  collectAchievements(state);
  return state;
}

export function applyKnock(state, { kind = "manual", now = Date.now(), rng = Math.random } = {}) {
  const next = clone(state);
  ensureDaily(next, now);
  let combo = next.combo;
  let crit = false;
  let gain = 1;
  if (kind === "manual") {
    const chained = next.combo > 0 && now >= next.lastKnockAt && now - next.lastKnockAt <= COMBO_WINDOW;
    combo = chained ? next.combo + 1 : 1;
    next.combo = combo;
    next.lastKnockAt = now;
    if (combo > next.bestCombo) next.bestCombo = combo;
    gain = 1 + Math.min(9, Math.floor((combo - 1) / 10));
    crit = rng() < CRIT_CHANCE;
    if (crit) {
      gain *= 3;
      next.crits += 1;
    }
  }
  next.knocks += 1;
  next.daily.knocks += 1;
  let bell = false;
  if (next.knocks % BELL_EVERY === 0) {
    gain += 18;
    bell = true;
  }
  credit(next, gain, now);
  return {
    state: next,
    gain,
    combo: kind === "manual" ? combo : next.combo,
    crit,
    bell,
    achievements: collectAchievements(next),
  };
}

export function buy(state, id) {
  const item = CATALOG.find((entry) => entry.id === id);
  if (!item) return fail("没有这件东西", state);
  if (state.unlocked.includes(id)) return fail("已经有了", state);
  if (state.merit < item.price) return fail("功德不够", state);
  const next = clone(state);
  next.merit -= item.price;
  next.spent += item.price;
  next.unlocked.push(id);
  return { ok: true, state: next, item, achievements: collectAchievements(next) };
}

export function equip(state, id) {
  const item = CATALOG.find((entry) => entry.id === id);
  if (!item) return fail("没有这件东西", state);
  if (!state.unlocked.includes(id)) return fail("还没请到", state);
  const next = clone(state);
  if (item.kind === "skin") next.equipped.skin = id;
  else if (item.kind === "scene") next.equipped.scene = id;
  else if (item.kind === "sound") next.equipped.sound = id;
  else if (item.kind === "auto") next.equipped.auto = next.equipped.auto === id ? "" : id;
  return { ok: true, state: next, item };
}

export function isEquipped(state, item) {
  if (item.kind === "skin") return state.equipped.skin === item.id;
  if (item.kind === "scene") return state.equipped.scene === item.id;
  if (item.kind === "sound") return state.equipped.sound === item.id;
  if (item.kind === "auto") return state.equipped.auto === item.id;
  return false;
}

export function signinPreview(state, now = Date.now()) {
  const today = dayKey(now);
  if (state.signinClaimed === today) {
    return { available: false, streak: state.streak.count, reward: 0 };
  }
  const streak = state.streak.last === prevDay(today) ? state.streak.count + 1 : 1;
  return { available: true, streak, reward: Math.min(108, 8 + streak * 8) };
}

export function claimSignin(state, now = Date.now()) {
  const preview = signinPreview(state, now);
  if (!preview.available) return fail("今日已领", state);
  const next = clone(state);
  next.streak = { last: dayKey(now), count: preview.streak };
  next.signinClaimed = dayKey(now);
  credit(next, preview.reward, now);
  return {
    ok: true,
    state: next,
    reward: preview.reward,
    streak: preview.streak,
    achievements: collectAchievements(next),
  };
}

export function addWish(state, text, now = Date.now()) {
  const clean = String(text || "").trim().replace(/\s+/g, " ").slice(0, 40);
  if (!clean) return fail("愿望是空的", state);
  if (state.wishes.length >= 30) return fail("愿望太多，先还几个", state);
  if (state.merit < WISH_COST) return fail("功德不够", state);
  const next = clone(state);
  next.merit -= WISH_COST;
  next.spent += WISH_COST;
  next.wishes.unshift({
    id: `${now}-${Math.floor(Math.random() * 1e6)}`,
    text: clean,
    at: now,
    done: false,
  });
  return { ok: true, state: next, achievements: collectAchievements(next) };
}

export function fulfillWish(state, id, now = Date.now()) {
  const next = clone(state);
  const wish = next.wishes.find((item) => item.id === id);
  if (!wish) return fail("找不到这个愿望", state);
  if (wish.done) return fail("已经还过了", state);
  wish.done = true;
  credit(next, 18, now);
  return { ok: true, state: next, bless: 18, achievements: collectAchievements(next) };
}

export function judgeHit(offsetMs) {
  if (!Number.isFinite(offsetMs)) return "miss";
  const delta = Math.abs(offsetMs);
  if (delta <= 60) return "perfect";
  if (delta <= 130) return "good";
  return "miss";
}

export function rhythmReward({ perfect = 0, good = 0, total = 0 } = {}) {
  const merit = int(perfect) * 3 + int(good);
  const perfectRun = total > 0 && int(perfect) === int(total);
  return { merit: merit + (perfectRun ? 48 : 0), perfectRun };
}

export function applyRhythm(state, result, now = Date.now()) {
  const perfect = int(result?.perfect);
  const good = int(result?.good);
  const miss = int(result?.miss);
  const total = int(result?.total);
  if (total <= 0 || total > 64 || perfect + good + miss !== total) return fail("这局不算", state);
  const reward = rhythmReward({ perfect, good, total });
  const next = clone(state);
  credit(next, reward.merit, now);
  const score = perfect * 2 + good;
  if (score > next.rhythmBest) next.rhythmBest = score;
  if (reward.perfectRun) next.rhythmPerfects += 1;
  return {
    ok: true,
    state: next,
    merit: reward.merit,
    perfectRun: reward.perfectRun,
    achievements: collectAchievements(next),
  };
}

export function patchSettings(state, patch = {}) {
  const next = clone(state);
  if (patch.volume !== undefined) next.settings.volume = clamp(Number(patch.volume), 0, 1, next.settings.volume);
  if (patch.haptic !== undefined) next.settings.haptic = Boolean(patch.haptic);
  if (patch.particles !== undefined) next.settings.particles = Boolean(patch.particles);
  if (patch.mute !== undefined) next.settings.mute = Boolean(patch.mute);
  return next;
}

export function bellRemain(knocks) {
  const mod = int(knocks) % BELL_EVERY;
  return mod === 0 ? BELL_EVERY : BELL_EVERY - mod;
}

function credit(state, amount, now) {
  const gain = int(amount);
  ensureDaily(state, now);
  state.merit += gain;
  state.lifetime += gain;
  state.daily.merit += gain;
  state.history[state.daily.date] = (state.history[state.daily.date] || 0) + gain;
  trimHistory(state, now);
}

function ensureDaily(state, now) {
  const day = dayKey(now);
  if (state.daily.date !== day) state.daily = { date: day, merit: 0, knocks: 0 };
}

function trimHistory(state, now) {
  const keep = new Set(recentKeys(now, 120));
  for (const key of Object.keys(state.history)) {
    if (!keep.has(key)) delete state.history[key];
  }
}

function collectAchievements(state) {
  const fresh = [];
  for (const item of ACHIEVEMENTS) {
    if (state.achievements.includes(item.id)) continue;
    if (item.test(state)) {
      state.achievements.push(item.id);
      fresh.push({ id: item.id, name: item.name, desc: item.desc });
    }
  }
  return fresh;
}

function clone(state) {
  return {
    ...state,
    streak: { ...state.streak },
    daily: { ...state.daily },
    history: { ...state.history },
    unlocked: [...state.unlocked],
    equipped: { ...state.equipped },
    settings: { ...state.settings },
    wishes: state.wishes.map((wish) => ({ ...wish })),
    achievements: [...state.achievements],
  };
}

function fail(reason, state) {
  return { ok: false, reason, state };
}

function int(value) {
  const n = Math.floor(Number(value));
  return Number.isFinite(n) && n > 0 ? n : 0;
}

function clamp(value, min, max, fallback) {
  if (!Number.isFinite(value)) return fallback;
  return Math.min(max, Math.max(min, value));
}

function cleanIds(list) {
  if (!Array.isArray(list)) return [...FREE_IDS];
  return unique(list.filter((id) => CATALOG.some((item) => item.id === id)));
}

function unique(list) {
  const out = [];
  for (const id of list) {
    if (!out.includes(id)) out.push(id);
  }
  return out;
}

function cleanWish(wish) {
  if (!wish || typeof wish.text !== "string") return null;
  const text = wish.text.trim().slice(0, 40);
  if (!text) return null;
  const id = typeof wish.id === "string" && wish.id.trim() ? wish.id : `wish-${text.length}-${text.charCodeAt(0)}`;
  return {
    id,
    text,
    at: Number.isFinite(wish.at) ? wish.at : Date.now(),
    done: wish.done === true,
  };
}

function cleanHistory(history) {
  const out = {};
  if (!history || typeof history !== "object") return out;
  for (const [key, value] of Object.entries(history)) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(key)) continue;
    out[key] = int(value);
  }
  return out;
}

function ownedKind(state, id, kind) {
  if (typeof id !== "string") return "";
  const item = CATALOG.find((entry) => entry.id === id && entry.kind === kind);
  if (!item || !state.unlocked.includes(id)) return "";
  return id;
}

function rollDaily(daily, now) {
  const day = dayKey(now);
  if (daily && daily.date === day) {
    return { date: day, merit: int(daily.merit), knocks: int(daily.knocks) };
  }
  return { date: day, merit: 0, knocks: 0 };
}
