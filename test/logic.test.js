import test from "node:test";
import assert from "node:assert/strict";
import {
  addWish,
  applyKnock,
  applyRhythm,
  bellRemain,
  buy,
  claimSignin,
  createState,
  daysSince,
  equip,
  formatNum,
  fulfillWish,
  judgeHit,
  load,
  patchSettings,
  rankOf,
  series,
  signinPreview,
  WISH_COST,
} from "../js/logic.js";

const noon = (y, m, d, h = 12) => new Date(y, m - 1, d, h).getTime();
const quiet = () => 0.99;

test("手动敲击连击、断连、暴击和百八", () => {
  const t0 = noon(2026, 6, 1);
  let state = createState(t0);
  const first = applyKnock(state, { now: t0, rng: quiet });
  assert.equal(state.knocks, 0);
  assert.equal(first.combo, 1);
  assert.equal(first.gain, 1);
  assert.equal(first.crit, false);
  assert.equal(first.state.lifetime, 1);

  let result = first;
  for (let i = 0; i < 10; i += 1) {
    result = applyKnock(result.state, { now: t0 + (i + 1) * 100, rng: quiet });
  }
  assert.equal(result.combo, 11);
  assert.equal(result.gain, 2);
  assert.equal(result.state.bestCombo, 11);

  const broken = applyKnock(result.state, { now: t0 + 10 * 100 + 701, rng: quiet });
  assert.equal(broken.combo, 1);
  assert.equal(broken.gain, 1);

  const crit = applyKnock(createState(t0), { now: t0, rng: () => 0 });
  assert.equal(crit.crit, true);
  assert.equal(crit.gain, 3);
  assert.equal(crit.state.crits, 1);

  let bellState = createState(t0);
  bellState = { ...bellState, knocks: 107 };
  const bell = applyKnock(bellState, { now: t0, rng: () => 0 });
  assert.equal(bell.bell, true);
  assert.equal(bell.state.knocks, 108);
  assert.equal(bell.gain, 21);
  assert.ok(bell.achievements.some((item) => item.id === "bai8"));
});

test("自动敲不打断连击", () => {
  const t0 = noon(2026, 6, 2);
  let state = applyKnock(createState(t0), { now: t0, rng: quiet }).state;
  state = applyKnock(state, { now: t0 + 200, rng: quiet }).state;
  assert.equal(state.combo, 2);
  const auto = applyKnock(state, { kind: "auto", now: t0 + 250, rng: () => 0 });
  assert.equal(auto.state.combo, 2);
  assert.equal(auto.state.lastKnockAt, t0 + 200);
  assert.equal(auto.crit, false);
  assert.equal(auto.gain, 1);
});

test("购买、装备和余额不会为负", () => {
  const t0 = noon(2026, 6, 3);
  let state = createState(t0);
  for (let i = 0; i < 800; i += 1) state = applyKnock(state, { now: t0 + i * 20, rng: quiet }).state;
  assert.ok(state.merit >= 800);
  const poor = buy(createState(t0), "gold");
  assert.equal(poor.ok, false);
  const bought = buy(state, "gold");
  assert.equal(bought.ok, true);
  assert.equal(bought.state.merit, state.merit - 800);
  assert.ok(bought.state.merit >= 0);
  const again = buy(bought.state, "gold");
  assert.equal(again.ok, false);
  const equipped = equip(bought.state, "gold");
  assert.equal(equipped.state.equipped.skin, "gold");
  const hired = buy(bought.state, "novice");
  assert.equal(hired.ok, true);
  const on = equip(hired.state, "novice");
  assert.equal(on.state.equipped.auto, "novice");
  const off = equip(on.state, "novice");
  assert.equal(off.ok, true);
  assert.equal(off.state.equipped.auto, "");
});

test("签到连续、断签和当天不能领两次", () => {
  let state = createState(noon(2026, 1, 1));
  let cursor = noon(2026, 1, 1);
  let last = cursor;
  for (let i = 0; i < 7; i += 1) {
    const result = claimSignin(state, cursor);
    assert.equal(result.ok, true);
    assert.equal(result.streak, i + 1);
    state = result.state;
    last = cursor;
    const next = new Date(cursor);
    next.setDate(next.getDate() + 1);
    cursor = next.getTime();
  }
  assert.ok(state.achievements.includes("streak7"));
  assert.equal(claimSignin(state, last).ok, false);
  const skipped = claimSignin(state, noon(2026, 1, 10));
  assert.equal(skipped.streak, 1);
  const preview = signinPreview(state, noon(2026, 1, 8));
  assert.equal(preview.available, true);
  assert.equal(preview.streak, 8);
  assert.equal(preview.reward, 8 + 8 * 8);
});

test("许愿会扣功德，还愿只生效一次", () => {
  const t0 = noon(2026, 6, 4);
  let state = createState(t0);
  for (let i = 0; i < WISH_COST; i += 1) state = applyKnock(state, { now: t0 + i, rng: quiet }).state;
  assert.equal(addWish(state, "   ").ok, false);
  const made = addWish(state, "  今晚早点睡  ", t0);
  assert.equal(made.ok, true);
  assert.equal(made.state.wishes[0].text, "今晚早点睡");
  assert.equal(made.state.merit, state.merit - WISH_COST);
  assert.ok(made.achievements.some((item) => item.id === "wish1"));
  const done = fulfillWish(made.state, made.state.wishes[0].id, t0);
  assert.equal(done.ok, true);
  assert.equal(done.bless, 18);
  assert.equal(fulfillWish(done.state, made.state.wishes[0].id, t0).ok, false);
  assert.equal(fulfillWish(done.state, "missing", t0).ok, false);

  let full = done.state;
  for (let i = 0; i < 40; i += 1) {
    const result = addWish({ ...full, merit: 1000, wishes: full.wishes }, `愿${i}`, t0 + i);
    if (!result.ok) {
      assert.equal(result.reason, "愿望太多，先还几个");
      break;
    }
    full = result.state;
  }
  assert.equal(full.wishes.length, 30);
});

test("功课判定和圆满奖励", () => {
  assert.equal(judgeHit(60), "perfect");
  assert.equal(judgeHit(-60), "perfect");
  assert.equal(judgeHit(61), "good");
  assert.equal(judgeHit(130), "good");
  assert.equal(judgeHit(131), "miss");
  assert.equal(judgeHit(Number.NaN), "miss");
  const state = createState(noon(2026, 6, 5));
  assert.equal(applyRhythm(state, { perfect: 1, good: 0, miss: 0, total: 2 }).ok, false);
  const clear = applyRhythm(state, { perfect: 16, good: 0, miss: 0, total: 16 });
  assert.equal(clear.merit, 96);
  assert.equal(clear.perfectRun, true);
  assert.equal(clear.state.rhythmPerfects, 1);
  const mixed = applyRhythm(state, { perfect: 1, good: 1, miss: 0, total: 2 });
  assert.equal(mixed.merit, 4);
  assert.equal(mixed.state.rhythmBest, 3);
});

test("损坏的存档会被修成能玩的账本", () => {
  assert.equal(load("{").knocks, 0);
  assert.equal(load("").lifetime, 0);
  const now = noon(2026, 6, 6);
  const state = load(JSON.stringify({
    merit: -20,
    lifetime: 5000,
    knocks: 1000.8,
    unlocked: ["lacquer", "lacquer", "nope", "gold"],
    equipped: { skin: "void", scene: "gold", sound: "bell", auto: "array" },
    wishes: [{ text: "  还在  ", done: true }, { text: "" }, "bad"],
    achievements: ["first", "first", "nope"],
    settings: { volume: 9, mute: true },
    history: { "bad": 4, "2026-06-06": 12 },
    daily: { date: "1999-01-01", merit: 50, knocks: 3 },
  }), now);
  assert.equal(state.merit, 0);
  assert.equal(state.lifetime, 5000);
  assert.equal(state.knocks, 1000);
  assert.deepEqual(state.unlocked.filter((id) => id === "lacquer"), ["lacquer"]);
  assert.equal(state.equipped.skin, "lacquer");
  assert.equal(state.equipped.scene, "night");
  assert.equal(state.equipped.sound, "wood");
  assert.equal(state.equipped.auto, "");
  assert.equal(state.wishes.length, 1);
  assert.equal(state.wishes[0].text, "还在");
  assert.equal(state.achievements.filter((id) => id === "first").length, 1);
  assert.equal(state.settings.volume, 1);
  assert.equal(state.settings.mute, true);
  assert.equal(state.history.bad, undefined);
  assert.equal(state.daily.date, "2026-06-06");
  assert.equal(state.daily.merit, 0);
  assert.ok(state.achievements.includes("qian"));
});

test("称号、数字、百八剩余和十四日", () => {
  assert.equal(rankOf(107).name, "凡夫");
  assert.equal(rankOf(108).name, "居士");
  assert.equal(rankOf(999999).name, "方丈");
  assert.equal(rankOf(1000000).name, "木鱼本鱼");
  assert.equal(formatNum(108), "108");
  assert.equal(formatNum(10000000), "1000万");
  assert.equal(bellRemain(0), 108);
  assert.equal(bellRemain(107), 1);
  assert.equal(bellRemain(108), 108);
  const now = noon(2026, 6, 18);
  const rows = series({ "2026-06-18": 5 }, now, 14);
  assert.equal(rows.length, 14);
  assert.equal(rows.at(-1).date, "2026-06-18");
  assert.equal(rows.at(-1).merit, 5);
  assert.equal(daysSince(now, now), 1);
  const patched = patchSettings(createState(now), { volume: Number.NaN, haptic: false });
  assert.equal(patched.settings.volume, 0.75);
  assert.equal(patched.settings.haptic, false);
});
