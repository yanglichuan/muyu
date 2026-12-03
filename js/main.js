import {
  ACHIEVEMENTS,
  AUTOS,
  CATALOG,
  COMBO_WINDOW,
  SCENES,
  SKINS,
  SOUNDS,
  STORAGE_KEY,
  WISH_COST,
  addWish,
  applyKnock,
  applyRhythm,
  bellRemain,
  buy,
  claimSignin,
  createState,
  dayKey,
  daysSince,
  equip,
  formatNum,
  fulfillWish,
  isEquipped,
  judgeHit,
  load,
  patchSettings,
  prevDay,
  rankOf,
  series,
  signinPreview,
} from "./logic.js";
import { createAudio } from "./audio.js";

const LINES = [
  "这一下，算数。",
  "心不定，就再敲一下。",
  "功德不急，手可以急。",
  "空格键也是木槌。",
  "连击的时候，别去看数字。",
  "百八声，烦恼换班。",
  "敲给自己听就好。",
];

const SKIN_TONES = {
  lacquer: ["#e7a090", "#9d342c", "#4a1518", "#f2d7a2", "rgba(255,226,196,.72)"],
  gold: ["#fff1c9", "#e0b45a", "#8a5a16", "#fff6d8", "rgba(255,244,214,.8)"],
  jade: ["#e7fff6", "#5ea58a", "#1c4038", "#d8ffe8", "rgba(232,255,244,.75)"],
  ink: ["#c5d0e4", "#3c4456", "#12141c", "#d5deef", "rgba(220,230,245,.55)"],
  sakura: ["#ffe4ee", "#e892ab", "#6e3148", "#ffd0e0", "rgba(255,230,238,.8)"],
  cyber: ["#e8ffff", "#2f7dff", "#160820", "#e6ff57", "rgba(190,255,255,.8)"],
};

const audio = createAudio();
const motionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");
let reduceMotion = motionQuery.matches;
let state = load(localStorage.getItem(STORAGE_KEY));
let currentView = "altar";
let session = null;
let autoTimer = 0;
let autoKey = "";
let saveTimer = 0;
let saveWarned = false;
let lastManual = 0;
let hitTimer = 0;
let comboLoop = 0;
let lastMeritText = "";
let slipClosedFor = "";
let canvasRaf = 0;
let lastFrame = 0;
const parts = [];
const drops = Array.from({ length: 70 }, () => makeDrop());
const flakes = Array.from({ length: 48 }, () => makeFlake());

const must = (id) => {
  const node = document.getElementById(id);
  if (!node) throw new Error(`缺少 #${id}`);
  return node;
};

const fishBtn = must("fish-btn");
const stage = must("stage");
const comboEl = must("combo");
const comboRing = must("combo-ring");
const comboCircle = must("combo-circle");
const beatRing = must("beat-ring");
const countNum = must("count-num");
const hint = must("hint");
const autoPill = must("auto-pill");
const merit = must("merit");
const rankEl = must("rank");
const rankLine = must("rank-line");
const meritSub = must("merit-sub");
const toBell = must("to-bell");
const streakLine = must("streak-line");
const muteBtn = must("mute");
const practiceStatus = must("practice-status");
const judge = must("judge");
const resultBox = must("result");
const stopBtn = must("stop-rhythm");
const vaultRoot = must("vault-root");
const vaultLead = must("vault-lead");
const claimBtn = must("claim-btn");
const bookStats = must("book-stats");
const bookChart = must("book-chart");
const wishForm = must("wish-form");
const wishInput = must("wish-input");
const wishError = must("wish-error");
const wishList = must("wish-list");
const achTitle = must("ach-title");
const achList = must("ach-list");
const volume = must("volume");
const volumeOut = must("volume-out");
const haptic = must("haptic");
const particles = must("particles");
const slip = must("slip");
const slipStreak = must("slip-streak");
const slipReward = must("slip-reward");
const resetDialog = must("reset-dialog");
const toasts = must("toasts");
const floats = must("floats");
const fx = must("fx");
const fxCtx = fx.getContext("2d");
const tempoButtons = [...document.querySelectorAll(".tempos button")];
let viewW = window.innerWidth;
let viewH = window.innerHeight;

function volumeLevel() {
  return state.settings.mute ? 0 : state.settings.volume;
}

function slipKey(now = Date.now()) {
  return `muyu.slip.${dayKey(now)}`;
}

function persistSoon() {
  window.clearTimeout(saveTimer);
  saveTimer = window.setTimeout(persistNow, 120);
}

function persistNow() {
  window.clearTimeout(saveTimer);
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {
    if (!saveWarned) {
      saveWarned = true;
      showToast("没能记下", "功德只留在这次打开里。");
    }
  }
}

function commit(result) {
  state = result.state;
  persistSoon();
  applyLook();
  renderHud();
  if (currentView === "vault") renderVault();
  if (currentView === "book") renderBook();
  for (const item of result.achievements || []) showAchievement(item);
  syncAuto();
}

function applyLook() {
  const tone = SKIN_TONES[state.equipped.skin] || SKIN_TONES.lacquer;
  const root = document.documentElement;
  root.style.setProperty("--hi", tone[0]);
  root.style.setProperty("--mid", tone[1]);
  root.style.setProperty("--lo", tone[2]);
  root.style.setProperty("--goldline", tone[3]);
  root.style.setProperty("--line", tone[4]);
  document.body.dataset.skin = state.equipped.skin;
  document.body.dataset.scene = state.equipped.scene;
  document.body.dataset.auto = state.equipped.auto ? "on" : "off";
  const stops = document.querySelectorAll("#bodyFill stop");
  [tone[0], tone[1], tone[2]].forEach((color, index) => stops[index]?.setAttribute("stop-color", color));
}

function streakCopy(now) {
  const preview = signinPreview(state, now);
  if (!preview.available) return `香火连续 ${state.streak.count} 日`;
  if (state.streak.last === prevDay(dayKey(now)) && state.streak.count > 0) {
    return `已连续 ${state.streak.count} 日 · 今日香未领`;
  }
  return "今日香火未领";
}

function renderHud() {
  const now = Date.now();
  const today = dayKey(now);
  if (state.daily.date !== today) {
    state = { ...state, daily: { date: today, merit: 0, knocks: 0 } };
    persistSoon();
  }
  const text = formatNum(state.lifetime);
  merit.textContent = text;
  merit.setAttribute("aria-label", `功德 ${state.lifetime}`);
  if (text !== lastMeritText) {
    lastMeritText = text;
    merit.classList.remove("pop");
    void merit.offsetWidth;
    merit.classList.add("pop");
  }
  const rank = rankOf(state.lifetime);
  rankEl.textContent = rank.name;
  rankLine.textContent = rank.next
    ? `距${rank.nextName}还差 ${formatNum(rank.next - state.lifetime)}`
    : "已是木鱼本鱼";
  const dailyMerit = state.daily.date === today ? state.daily.merit : 0;
  const dailyKnocks = state.daily.date === today ? state.daily.knocks : 0;
  meritSub.textContent = `结余 ${formatNum(state.merit)} · 今日 +${formatNum(dailyMerit)} · ${formatNum(dailyKnocks)} 声`;
  toBell.textContent = `再 ${bellRemain(state.knocks)} 声到百八`;
  streakLine.textContent = streakCopy(now);
  hint.textContent = state.knocks === 0 ? "轻点木鱼，或按空格" : LINES[Math.floor(state.knocks / 8) % LINES.length];
  const auto = AUTOS.find((item) => item.id === state.equipped.auto);
  autoPill.hidden = !auto;
  if (auto) autoPill.textContent = `${auto.name}在敲 · 停下`;
  muteBtn.setAttribute("aria-pressed", state.settings.mute ? "true" : "false");
  muteBtn.classList.toggle("is-muted", state.settings.mute);
  muteBtn.setAttribute("aria-label", state.settings.mute ? "打开声音" : "关闭声音");
  document.body.dataset.auto = state.equipped.auto ? "on" : "off";
}

function setView(name) {
  if (!["altar", "practice", "vault", "book"].includes(name)) return;
  if (currentView === "practice" && name !== "practice" && session) clearSession({ toast: true });
  currentView = name;
  document.body.dataset.view = name;
  for (const id of ["altar", "practice", "vault", "book"]) {
    must(`view-${id}`).hidden = id !== name;
  }
  for (const button of document.querySelectorAll(".dock [data-view]")) {
    button.setAttribute("aria-current", button.dataset.view === name ? "page" : "false");
  }
  if (name === "altar" || name === "practice") {
    stage.hidden = false;
    must(name === "practice" ? "practice-slot" : "stage-slot").append(stage);
  }
  if (name === "vault") renderVault();
  if (name === "book") renderBook();
  if (name !== "altar") {
    comboEl.hidden = true;
    comboRing.hidden = true;
  }
  syncAuto();
  if (name === "altar") ensureComboLoop();
}

function renderVault() {
  vaultLead.textContent = `结余 ${formatNum(state.merit)}。请木鱼、换殿堂，或找个人帮忙敲。`;
  vaultRoot.replaceChildren();
  for (const [title, items] of [["木鱼", SKINS], ["殿堂", SCENES], ["声音", SOUNDS], ["助手", AUTOS]]) {
    const heading = document.createElement("h3");
    heading.className = "group-title";
    heading.textContent = title;
    vaultRoot.append(heading);
    for (const item of items) vaultRoot.append(itemCard(item));
  }
}

function itemCard(item) {
  const card = document.createElement("article");
  card.className = "card";
  if (isEquipped(state, item)) card.classList.add("on");
  const head = document.createElement("div");
  head.className = "card-name";
  if (item.kind === "skin" || item.kind === "scene") {
    const swatch = document.createElement("i");
    swatch.className = "swatch";
    swatch.dataset[item.kind] = item.id;
    head.append(swatch);
  }
  const name = document.createElement("strong");
  name.textContent = item.name;
  head.append(name);
  const blurb = document.createElement("p");
  blurb.textContent = item.blurb;
  const button = document.createElement("button");
  button.type = "button";
  button.dataset.id = item.id;
  const owned = state.unlocked.includes(item.id);
  const equipped = isEquipped(state, item);
  if (!owned) {
    button.dataset.action = "buy";
    button.textContent = `请入 · ${formatNum(item.price)}`;
  } else if (item.kind === "auto") {
    button.dataset.action = "equip";
    button.textContent = equipped ? "歇下" : "请上场";
  } else if (equipped) {
    button.dataset.action = "none";
    button.disabled = true;
    button.textContent = "使用中";
  } else {
    button.dataset.action = "equip";
    button.textContent = "换上";
  }
  card.append(head, button, blurb);
  return card;
}

function renderBook() {
  const now = Date.now();
  const preview = signinPreview(state, now);
  claimBtn.disabled = !preview.available;
  claimBtn.textContent = preview.available ? `领今日香 · +${preview.reward}` : "今日香已领";
  bookStats.replaceChildren();
  const cells = [
    ["累计功德", formatNum(state.lifetime)],
    ["结余", formatNum(state.merit)],
    ["敲击", formatNum(state.knocks)],
    ["最高连击", formatNum(state.bestCombo)],
    ["暴击", formatNum(state.crits)],
    ["相识", `第 ${daysSince(state.createdAt, now)} 日`],
  ];
  for (const [label, value] of cells) {
    const cell = document.createElement("div");
    cell.className = "stat";
    const strong = document.createElement("b");
    strong.textContent = value;
    const span = document.createElement("span");
    span.textContent = label;
    cell.append(strong, span);
    bookStats.append(cell);
  }
  renderChart(now);
  renderWishes();
  renderAchievements();
  if (document.activeElement !== volume) {
    volume.value = String(Math.round(state.settings.volume * 100));
    volumeOut.textContent = volume.value;
  }
  if (document.activeElement !== haptic) haptic.checked = state.settings.haptic;
  if (document.activeElement !== particles) particles.checked = state.settings.particles;
}

function renderChart(now) {
  const rows = series(state.history, now, 14);
  const max = Math.max(1, ...rows.map((row) => row.merit));
  bookChart.replaceChildren();
  rows.forEach((row, index) => {
    const bar = document.createElement("div");
    bar.className = index === rows.length - 1 ? "bar today" : "bar";
    bar.style.setProperty("--h", String(row.merit / max));
    bar.setAttribute("aria-label", `${row.date}，功德 ${row.merit}`);
    const mark = document.createElement("i");
    const label = document.createElement("em");
    label.textContent = row.date.slice(8);
    bar.append(mark, label);
    bookChart.append(bar);
  });
}

function renderWishes() {
  wishList.replaceChildren();
  if (state.wishes.length === 0) {
    const empty = document.createElement("li");
    empty.textContent = "还没有写下愿望。";
    wishList.append(empty);
    return;
  }
  for (const wish of state.wishes) {
    const item = document.createElement("li");
    const text = document.createElement("p");
    text.textContent = wish.text;
    if (wish.done) text.className = "done";
    item.append(text);
    if (wish.done) {
      const done = document.createElement("span");
      done.textContent = "已还";
      item.append(done);
    } else {
      const button = document.createElement("button");
      button.type = "button";
      button.dataset.wish = wish.id;
      button.textContent = "还愿";
      item.append(button);
    }
    wishList.append(item);
  }
}

function renderAchievements() {
  achTitle.textContent = `成就 ${state.achievements.length} / ${ACHIEVEMENTS.length}`;
  achList.replaceChildren();
  for (const item of ACHIEVEMENTS) {
    const row = document.createElement("li");
    const got = state.achievements.includes(item.id);
    if (got) row.className = "got";
    const name = document.createElement("strong");
    name.textContent = got ? item.name : `${item.name} · 未达成`;
    const desc = document.createElement("span");
    desc.textContent = item.desc;
    row.append(name, desc);
    achList.append(row);
  }
}

function syncAuto() {
  const item = AUTOS.find((entry) => entry.id === state.equipped.auto);
  const active = Boolean(item) && currentView === "altar" && !document.hidden;
  const key = active ? `${item.id}:${item.rate}` : "";
  if (key === autoKey) return;
  autoKey = key;
  if (autoTimer) window.clearInterval(autoTimer);
  autoTimer = 0;
  if (!active) return;
  autoTimer = window.setInterval(autoKnock, Math.max(80, Math.round(1000 / item.rate)));
}

function manualKnock() {
  const now = Date.now();
  if (now - lastManual < 20) return;
  lastManual = now;
  const result = applyKnock(state, { kind: "manual", now, rng: Math.random });
  commit(result);
  audio.playKnock(state.equipped.sound, volumeLevel(), { crit: result.crit, milestone: result.bell });
  floatText(knockText(result), result.crit ? "crit" : result.bell ? "bell" : "");
  punch(result.crit);
  if (state.settings.particles) burst(result.crit ? 26 : 12);
  if (state.settings.haptic && navigator.vibrate) navigator.vibrate(result.crit ? 16 : 8);
  ensureComboLoop();
}

function autoKnock() {
  if (currentView !== "altar" || document.hidden) return;
  const result = applyKnock(state, { kind: "auto", now: Date.now(), rng: Math.random });
  commit(result);
  audio.playKnock(state.equipped.sound, volumeLevel() * 0.45, { milestone: result.bell });
  if (result.bell) floatText(`百八 +${result.gain}`, "bell");
  if (state.settings.particles && result.state.knocks % 2 === 0) burst(6);
  punch(false);
}

function knockText(result) {
  if (result.crit && result.bell) return `善哉 · 百八 +${result.gain}`;
  if (result.crit) return `善哉 +${result.gain}`;
  if (result.bell) return `百八 +${result.gain}`;
  return `+${result.gain}`;
}

function onFish() {
  audio.resume();
  if (currentView === "practice") {
    if (session) rhythmTap(performance.now());
    else setJudge("先选一个板式", "early");
    return;
  }
  if (currentView === "altar") manualKnock();
}

function punch(crit) {
  fishBtn.classList.remove("hit");
  void fishBtn.offsetWidth;
  fishBtn.classList.add("hit");
  window.clearTimeout(hitTimer);
  hitTimer = window.setTimeout(() => fishBtn.classList.remove("hit"), 190);
  if (!crit || reduceMotion) return;
  document.body.classList.remove("shake");
  void document.body.offsetWidth;
  document.body.classList.add("shake");
  window.setTimeout(() => document.body.classList.remove("shake"), 200);
}

function floatText(text, tone) {
  const node = document.createElement("span");
  node.className = `float${tone ? ` ${tone}` : ""}`;
  node.textContent = text;
  const rect = fishBtn.getBoundingClientRect();
  node.style.left = `${rect.left + rect.width * (0.42 + Math.random() * 0.16)}px`;
  node.style.top = `${rect.top + 6}px`;
  floats.append(node);
  while (floats.children.length > 4) floats.firstChild.remove();
  window.setTimeout(() => node.remove(), reduceMotion ? 420 : 640);
}

function ensureComboLoop() {
  if (comboLoop) return;
  const tick = () => {
    const alive = state.combo > 1 && Date.now() - state.lastKnockAt <= COMBO_WINDOW && currentView === "altar";
    if (!alive) {
      if (state.combo && Date.now() - state.lastKnockAt > COMBO_WINDOW) state.combo = 0;
      comboEl.hidden = true;
      comboRing.hidden = true;
      fishBtn.classList.remove("fever", "blaze");
      comboLoop = 0;
      return;
    }
    comboEl.hidden = false;
    comboEl.textContent = `连击 ${state.combo}`;
    comboRing.hidden = false;
    const remain = 1 - (Date.now() - state.lastKnockAt) / COMBO_WINDOW;
    comboCircle.style.strokeDashoffset = String(295.3 * (1 - Math.max(0, Math.min(1, remain))));
    fishBtn.classList.toggle("fever", state.combo >= 20);
    fishBtn.classList.toggle("blaze", state.combo >= 50);
    comboLoop = requestAnimationFrame(tick);
  };
  comboLoop = requestAnimationFrame(tick);
}

function setTemposDisabled(disabled) {
  for (const button of tempoButtons) button.disabled = disabled;
  stopBtn.hidden = !disabled;
}

function clearSession({ toast = false } = {}) {
  const had = Boolean(session);
  if (session?.raf) cancelAnimationFrame(session.raf);
  session = null;
  beatRing.hidden = true;
  countNum.hidden = true;
  setTemposDisabled(false);
  if (toast && had) {
    showToast("功课中断", "这局没有记功德。");
    practiceStatus.textContent = "选一个板式就开始。";
    judge.textContent = "";
  }
}

function startRhythm(bpm) {
  clearSession();
  audio.resume();
  const interval = 60000 / bpm;
  const lead = performance.now() + 80;
  session = {
    interval,
    count: 16,
    lead,
    start: lead + interval * 3,
    judged: Array(16).fill(null),
    perfect: 0,
    good: 0,
    miss: 0,
    soundCursor: -1,
    raf: 0,
  };
  resultBox.hidden = true;
  resultBox.replaceChildren();
  judge.textContent = "";
  setTemposDisabled(true);
  const loop = (now) => {
    if (!session) return;
    stepRhythm(now);
    if (session) session.raf = requestAnimationFrame(loop);
  };
  session.raf = requestAnimationFrame(loop);
}

function stepRhythm(now) {
  const current = session;
  if (!current) return;
  const due = Math.floor((now - current.lead) / current.interval);
  if (due > current.soundCursor && due < 3 + current.count) {
    current.soundCursor = due;
    if (due >= 0) audio.playTick(due < 3 ? "count" : "beat", volumeLevel());
  }
  if (now < current.start) {
    const left = Math.ceil((current.start - now) / current.interval);
    countNum.hidden = false;
    countNum.textContent = String(Math.min(3, Math.max(1, left)));
    beatRing.hidden = true;
    practiceStatus.textContent = "预备";
    return;
  }
  countNum.hidden = true;
  for (let i = 0; i < current.count; i += 1) {
    if (!session) return;
    if (current.judged[i] == null && now > current.start + i * current.interval + 130) markBeat(i, "miss");
  }
  if (!session) return;
  const upcoming = current.judged.findIndex((item) => item == null);
  if (upcoming < 0) return;
  const phase = (current.start + upcoming * current.interval - now) / current.interval;
  const amount = Math.max(0, Math.min(1.15, phase));
  beatRing.hidden = false;
  beatRing.style.transform = `scale(${0.66 + amount * 0.72})`;
  beatRing.style.opacity = String(Math.max(0.2, Math.min(1, 1.1 - amount * 0.45)));
  practiceStatus.textContent = `第 ${upcoming + 1} / ${current.count} 声`;
}

function rhythmTap(now) {
  if (!session || now < session.start) return;
  const index = session.judged.findIndex((item) => item == null);
  if (index < 0) return;
  const offset = now - (session.start + index * session.interval);
  if (offset < -130) {
    if (offset > -260) setJudge("早了", "early");
    return;
  }
  markBeat(index, offset > 130 ? "miss" : judgeHit(offset));
}

function markBeat(index, judgement) {
  if (!session || session.judged[index] != null) return;
  if (!["perfect", "good", "miss"].includes(judgement)) return;
  session.judged[index] = judgement;
  session[judgement] += 1;
  if (judgement !== "miss") {
    punch(false);
    audio.playKnock(state.equipped.sound, volumeLevel() * 0.9, {});
    if (state.settings.particles) burst(8);
  }
  setJudge(judgement === "perfect" ? "完美" : judgement === "good" ? "不错" : "落空", judgement);
  if (session?.judged.every((item) => item != null)) finishRhythm();
}

function finishRhythm() {
  if (!session) return;
  const summary = {
    perfect: session.perfect,
    good: session.good,
    miss: session.miss,
    total: session.count,
  };
  clearSession();
  const applied = applyRhythm(state, summary, Date.now());
  if (!applied.ok) {
    showToast("这局不算", applied.reason);
    return;
  }
  commit(applied);
  const title = applied.perfectRun ? "圆满" : "功课作完";
  const heading = document.createElement("h3");
  heading.textContent = title;
  const detail = document.createElement("p");
  detail.textContent = `完美 ${summary.perfect} · 不错 ${summary.good} · 落空 ${summary.miss}`;
  const gain = document.createElement("p");
  gain.className = "gain";
  gain.textContent = applied.merit > 0 ? `功德 +${formatNum(applied.merit)}` : "这回先听个响";
  resultBox.replaceChildren(heading, detail, gain);
  resultBox.hidden = false;
  resultBox.scrollIntoView({ block: "nearest" });
  practiceStatus.textContent = "可以再选一个板式。";
  showToast(title, applied.merit > 0 ? `功德 +${applied.merit}` : "十六声都过去了。");
}

function setJudge(text, kind) {
  judge.textContent = text;
  judge.className = `judge ${kind || ""}`;
}

function claimToday() {
  const result = claimSignin(state, Date.now());
  if (!result.ok) {
    showToast(result.reason, "");
    return false;
  }
  commit(result);
  floatText(`香火 +${result.reward}`, "bell");
  showToast("今日香火", `连续 ${result.streak} 日，功德 +${result.reward}`);
  return true;
}

function maybeOpenSlip() {
  const now = Date.now();
  const today = dayKey(now);
  const preview = signinPreview(state, now);
  if (!preview.available || slip.open || slipClosedFor === today) return;
  try {
    if (sessionStorage.getItem(slipKey(now))) {
      slipClosedFor = today;
      return;
    }
  } catch {
    /* 隐私模式不记这次有没有关掉 */
  }
  slipStreak.textContent = String(preview.streak);
  slipReward.textContent = `+${formatNum(preview.reward)}`;
  slip.showModal();
  must("slip-claim").focus();
}

function showToast(title, desc) {
  const node = document.createElement("div");
  node.className = "toast";
  const strong = document.createElement("strong");
  strong.textContent = title;
  node.append(strong);
  if (desc) {
    const span = document.createElement("span");
    span.textContent = desc;
    node.append(span);
  }
  toasts.append(node);
  while (toasts.children.length > 3) toasts.firstChild.remove();
  window.setTimeout(() => node.remove(), 2800);
}

function showAchievement(item) {
  showToast(`成就 · ${item.name}`, item.desc);
}

function exportCard() {
  const canvas = document.createElement("canvas");
  canvas.width = 1080;
  canvas.height = 1440;
  const pen = canvas.getContext("2d");
  if (!pen) {
    showToast("没能生成", "这台浏览器不支持画布。");
    return;
  }
  pen.fillStyle = "#140f0c";
  pen.fillRect(0, 0, 1080, 1440);
  pen.strokeStyle = "rgba(242,215,162,.75)";
  pen.lineWidth = 4;
  pen.strokeRect(56, 56, 968, 1328);
  pen.fillStyle = "#e7a090";
  pen.beginPath();
  pen.ellipse(760, 980, 180, 120, -0.2, 0, Math.PI * 2);
  pen.fill();
  pen.fillStyle = "#f2d7a2";
  pen.font = "72px 'ZCOOL XiaoWei', 'Songti SC', serif";
  pen.fillText("夜殿木鱼", 120, 230);
  pen.font = "36px 'Noto Serif SC', 'Songti SC', serif";
  pen.fillStyle = "#d9cbb6";
  pen.fillText(rankOf(state.lifetime).name, 120, 300);
  const number = formatNum(state.lifetime);
  fitFont(pen, number, 840, 150);
  pen.fillStyle = "#f6e2b8";
  pen.fillText(number, 120, 520);
  pen.font = "36px 'Noto Serif SC', 'Songti SC', serif";
  pen.fillStyle = "#f3e6cf";
  const todayMerit = state.daily.date === dayKey(Date.now()) ? state.daily.merit : 0;
  const lines = [
    `今日功德 +${formatNum(todayMerit)}`,
    `敲击 ${formatNum(state.knocks)} 声`,
    `最高连击 ${formatNum(state.bestCombo)}`,
    dayKey(Date.now()),
  ];
  lines.forEach((line, index) => pen.fillText(line, 120, 680 + index * 64));
  pen.fillStyle = "#a68445";
  pen.font = "32px 'Noto Serif SC', 'Songti SC', serif";
  pen.fillText("这一下，算数。", 120, 1120);
  const link = document.createElement("a");
  link.href = canvas.toDataURL("image/png");
  link.download = `夜殿木鱼-${dayKey(Date.now())}.png`;
  link.click();
}

function fitFont(pen, text, max, size) {
  let next = size;
  pen.font = `${next}px "Noto Serif SC", "Songti SC", serif`;
  while (next > 48 && pen.measureText(text).width > max) {
    next -= 6;
    pen.font = `${next}px "Noto Serif SC", "Songti SC", serif`;
  }
}

function doReset() {
  clearSession();
  if (autoTimer) window.clearInterval(autoTimer);
  autoTimer = 0;
  autoKey = "";
  state = createState(Date.now());
  slipClosedFor = "";
  try { sessionStorage.removeItem(slipKey()); } catch { /* 清不掉也不影响新账本 */ }
  persistNow();
  applyLook();
  renderHud();
  setView("altar");
  showToast("已清空", "从头再敲。");
  maybeOpenSlip();
}

function resizeCanvas() {
  const dpr = Math.min(2, window.devicePixelRatio || 1);
  viewW = window.innerWidth;
  viewH = window.innerHeight;
  fx.width = Math.floor(viewW * dpr);
  fx.height = Math.floor(viewH * dpr);
  fx.style.width = `${viewW}px`;
  fx.style.height = `${viewH}px`;
  fxCtx?.setTransform(dpr, 0, 0, dpr, 0, 0);
}

function fishPoint() {
  const rect = fishBtn.getBoundingClientRect();
  return { x: rect.left + rect.width * 0.62, y: rect.top + rect.height * 0.42 };
}

function burst(count) {
  if (reduceMotion || !state.settings.particles) return;
  const origin = fishPoint();
  const color = getComputedStyle(document.documentElement).getPropertyValue("--goldline").trim() || "#f2d7a2";
  for (let i = 0; i < count; i += 1) {
    const angle = Math.random() * Math.PI * 2;
    const speed = 40 + Math.random() * 180;
    parts.push({
      x: origin.x,
      y: origin.y,
      vx: Math.cos(angle) * speed,
      vy: Math.sin(angle) * speed - 40,
      life: 1,
      decay: 0.8 + Math.random() * 1.1,
      size: 1.4 + Math.random() * 2.4,
      color,
    });
  }
  while (parts.length > 180) parts.shift();
}

function makeDrop() {
  return { x: Math.random(), y: Math.random(), v: 420 + Math.random() * 380 };
}
function makeFlake() {
  return { x: Math.random(), y: Math.random(), v: 24 + Math.random() * 36, r: 1 + Math.random() * 2.2, drift: Math.random() * 20 };
}

function drawFrame(now) {
  if (!fxCtx) return;
  const dt = Math.min(0.034, (now - lastFrame) / 1000 || 0.016);
  lastFrame = now;
  fxCtx.clearRect(0, 0, viewW, viewH);
  if (reduceMotion) return;
  if (state.settings.particles) drawWeather(dt, now);
  for (let i = parts.length - 1; i >= 0; i -= 1) {
    const bit = parts[i];
    bit.life -= dt * bit.decay;
    if (bit.life <= 0) {
      parts.splice(i, 1);
      continue;
    }
    bit.vy += 260 * dt;
    bit.x += bit.vx * dt;
    bit.y += bit.vy * dt;
    fxCtx.globalAlpha = Math.max(0, bit.life);
    fxCtx.fillStyle = bit.color;
    fxCtx.beginPath();
    fxCtx.arc(bit.x, bit.y, bit.size, 0, Math.PI * 2);
    fxCtx.fill();
  }
  fxCtx.globalAlpha = 1;
}

function drawWeather(dt, now) {
  const scene = state.equipped.scene;
  if (scene === "rain") {
    fxCtx.strokeStyle = "rgba(214,224,232,.35)";
    fxCtx.lineWidth = 1;
    for (const drop of drops) {
      drop.y += drop.v * dt / viewH;
      if (drop.y > 1.05) drop.y = -0.05;
      const x = drop.x * viewW;
      const y = drop.y * viewH;
      fxCtx.beginPath();
      fxCtx.moveTo(x, y);
      fxCtx.lineTo(x - 5, y + 16);
      fxCtx.stroke();
    }
  } else if (scene === "snow") {
    fxCtx.fillStyle = "rgba(244,248,255,.8)";
    for (const flake of flakes) {
      flake.y += flake.v * dt / viewH;
      if (flake.y > 1.05) flake.y = -0.04;
      const x = (flake.x * viewW + Math.sin(now / 700 + flake.drift) * 12);
      fxCtx.beginPath();
      fxCtx.arc(x, flake.y * viewH, flake.r, 0, Math.PI * 2);
      fxCtx.fill();
    }
  }
}

function startCanvas() {
  if (canvasRaf || !fxCtx) return;
  lastFrame = performance.now();
  const loop = (now) => {
    canvasRaf = requestAnimationFrame(loop);
    drawFrame(now);
  };
  canvasRaf = requestAnimationFrame(loop);
}

function stopCanvas() {
  if (canvasRaf) cancelAnimationFrame(canvasRaf);
  canvasRaf = 0;
}

fishBtn.addEventListener("pointerdown", (event) => {
  if (event.button > 0) return;
  onFish();
});
autoPill.addEventListener("click", () => {
  if (!state.equipped.auto) return;
  const result = equip(state, state.equipped.auto);
  if (result.ok) commit(result);
});
muteBtn.addEventListener("click", () => {
  state = patchSettings(state, { mute: !state.settings.mute });
  persistSoon();
  renderHud();
  if (!state.settings.mute) {
    audio.resume();
    audio.playKnock(state.equipped.sound, volumeLevel(), {});
  }
});
document.querySelector(".dock").addEventListener("click", (event) => {
  const button = event.target.closest("button[data-view]");
  if (button) setView(button.dataset.view);
});
document.querySelector(".tempos").addEventListener("click", (event) => {
  const button = event.target.closest("button[data-bpm]");
  if (!button || button.disabled) return;
  const bpm = Number(button.dataset.bpm);
  if ([72, 96, 132].includes(bpm)) startRhythm(bpm);
});
stopBtn.addEventListener("click", () => clearSession({ toast: true }));
vaultRoot.addEventListener("click", (event) => {
  const button = event.target.closest("button[data-id]");
  if (!button || button.disabled) return;
  const id = button.dataset.id;
  if (button.dataset.action === "buy") {
    const bought = buy(state, id);
    if (!bought.ok) {
      const item = CATALOG.find((entry) => entry.id === id);
      const lack = item ? Math.max(0, item.price - state.merit) : 0;
      showToast(bought.reason, lack ? `还差 ${formatNum(lack)}` : "");
      return;
    }
    const equipped = equip(bought.state, id);
    commit({ state: equipped.ok ? equipped.state : bought.state, achievements: bought.achievements });
    showToast("请到了", bought.item.name);
    return;
  }
  if (button.dataset.action === "equip") {
    const result = equip(state, id);
    if (!result.ok) {
      showToast(result.reason, "");
      return;
    }
    commit(result);
  }
});
claimBtn.addEventListener("click", claimToday);
wishForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const result = addWish(state, wishInput.value, Date.now());
  if (!result.ok) {
    wishError.textContent = result.reason;
    return;
  }
  wishInput.value = "";
  wishError.textContent = "";
  commit(result);
  showToast("愿望供上了", `花去 ${WISH_COST} 功德`);
});
wishList.addEventListener("click", (event) => {
  const button = event.target.closest("button[data-wish]");
  if (!button) return;
  const result = fulfillWish(state, button.dataset.wish, Date.now());
  if (!result.ok) {
    wishError.textContent = result.reason;
    return;
  }
  wishError.textContent = "";
  commit(result);
  showToast("还愿", `功德 +${result.bless}`);
});
volume.addEventListener("input", () => {
  volumeOut.textContent = volume.value;
  state = patchSettings(state, { volume: Number(volume.value) / 100 });
  persistSoon();
});
haptic.addEventListener("change", () => {
  state = patchSettings(state, { haptic: haptic.checked });
  persistSoon();
});
particles.addEventListener("change", () => {
  state = patchSettings(state, { particles: particles.checked });
  persistSoon();
  if (!state.settings.particles) parts.length = 0;
});
must("export-card").addEventListener("click", exportCard);
must("reset-open").addEventListener("click", () => {
  resetDialog.showModal();
  must("reset-no").focus();
});
must("reset-no").addEventListener("click", () => resetDialog.close());
must("reset-yes").addEventListener("click", () => {
  resetDialog.close();
  doReset();
});
must("slip-later").addEventListener("click", () => slip.close());
must("slip-claim").addEventListener("click", () => {
  claimToday();
  if (slip.open) slip.close();
});
slip.addEventListener("close", () => {
  slipClosedFor = dayKey();
  try { sessionStorage.setItem(slipKey(), "1"); } catch { /* 记不住就下次再问 */ }
});
document.addEventListener("keydown", (event) => {
  if (event.metaKey || event.ctrlKey || event.altKey) return;
  const tag = document.activeElement?.tagName;
  const typing = tag === "INPUT" || tag === "TEXTAREA" || document.activeElement?.isContentEditable;
  if (typing || document.querySelector("dialog[open]")) return;
  if (event.code === "Space" || (event.code === "Enter" && document.activeElement === fishBtn)) {
    if (event.code === "Space" && document.activeElement?.tagName === "BUTTON" && document.activeElement !== fishBtn) return;
    event.preventDefault();
    onFish();
    return;
  }
  if (event.key === "m" || event.key === "M") {
    muteBtn.click();
    return;
  }
  const views = { Digit1: "altar", Digit2: "practice", Digit3: "vault", Digit4: "book" };
  if (views[event.code]) setView(views[event.code]);
});
document.addEventListener("visibilitychange", () => {
  if (document.hidden) stopCanvas();
  else startCanvas();
  syncAuto();
});
window.addEventListener("pagehide", persistNow);
window.addEventListener("resize", resizeCanvas);
motionQuery.addEventListener("change", (event) => {
  reduceMotion = event.matches;
  if (reduceMotion) {
    parts.length = 0;
    stopCanvas();
    fxCtx?.clearRect(0, 0, viewW, viewH);
  } else {
    startCanvas();
  }
});

fx.style.position = "fixed";
fx.style.inset = "0";
fx.style.zIndex = "1";
fx.style.pointerEvents = "none";
resizeCanvas();
applyLook();
renderHud();
setView("altar");
maybeOpenSlip();
startCanvas();
window.setInterval(() => {
  const today = dayKey(Date.now());
  if (state.daily.date !== today || signinPreview(state, Date.now()).available) {
    renderHud();
    if (currentView === "book") renderBook();
    maybeOpenSlip();
  }
}, 30000);
