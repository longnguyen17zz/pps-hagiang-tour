import { random, shards, type Point } from "./shatter-geometry";

/** Lengths are in em of the headline, times in seconds, angles in radians. */
const SHARD = 0.13;
const IRREGULARITY = 0.85;
const CRACK_RADIUS = 0.6;
const CRACK_GAP = 0.055;
const HEAL = 0.9;
const BLAST_RADIUS = 0.75;
const INTRO = 1.5;
const INTRO_STAGGER = 0.7;
/** How fast pieces return: a spring without overshoot. */
const STIFFNESS = 6.5;
const CAMERA = 5;
const LIGHT = [-0.42, -0.58, 0.7] as const;

interface Shard {
  /** Outline, relative to the center. */
  outline: Point[];
  x: number;
  y: number;
  /** Place in the sprite sheets, in device pixels. */
  sheet: { x: number; y: number; width: number; height: number };
  /** Left top corner of the sprite, relative to the center. */
  left: number;
  top: number;
  chance: [number, number, number, number];
  crack: number;
  /** x, y, z in pixels, then the turns around the three axes. */
  offset: number[];
  speed: number[];
  /** Seconds left before the piece heads home. */
  flight: number;
  loose: boolean;
}

interface Sheets {
  text: HTMLCanvasElement;
  front: HTMLCanvasElement;
  back: HTMLCanvasElement;
  shade: HTMLCanvasElement;
  shine: HTMLCanvasElement;
  edge: HTMLCanvasElement;
}

const mix = (a: number, b: number, t: number) => a + (b - a) * t;
const clamp = (value: number) => Math.min(1, Math.max(0, value));

function sheet(width: number, height: number): [HTMLCanvasElement, CanvasRenderingContext2D] {
  const canvas = document.createElement("canvas");
  canvas.width = Math.max(1, Math.ceil(width));
  canvas.height = Math.max(1, Math.ceil(height));
  return [canvas, canvas.getContext("2d", { willReadFrequently: true })!];
}

function trace(ctx: CanvasRenderingContext2D, outline: Point[], x: number, y: number) {
  outline.forEach(([px, py], i) => (i ? ctx.lineTo(x + px, y + py) : ctx.moveTo(x + px, y + py)));
  ctx.closePath();
}

/** Paints the headline exactly over the one the browser laid out, line breaks included. */
function paintText(ctx: CanvasRenderingContext2D, heading: HTMLElement, origin: DOMRect, ratio: number) {
  const style = getComputedStyle(heading);
  ctx.setTransform(ratio, 0, 0, ratio, 0, 0);
  ctx.font = `${style.fontStyle} ${style.fontWeight} ${style.fontSize} ${style.fontFamily}`;
  ctx.fillStyle = "#fff";
  if ("letterSpacing" in ctx && style.letterSpacing !== "normal") ctx.letterSpacing = style.letterSpacing;
  const walker = document.createTreeWalker(heading, NodeFilter.SHOW_TEXT);
  const range = document.createRange();
  for (let node = walker.nextNode(); node; node = walker.nextNode()) {
    for (const word of node.textContent!.matchAll(/\S+/g)) {
      range.setStart(node, word.index);
      range.setEnd(node, word.index + word[0].length);
      const box = range.getBoundingClientRect();
      const metrics = ctx.measureText(word[0]);
      const slack = (box.height - metrics.fontBoundingBoxAscent - metrics.fontBoundingBoxDescent) / 2;
      ctx.fillText(word[0], box.left - origin.left, box.top - origin.top + slack + metrics.fontBoundingBoxAscent);
    }
  }
}

export interface ShatterEngine {
  intro(): void;
  point(x: number, y: number): void;
  leave(): void;
  /** @returns whether there was anything to break at this spot */
  shatter(x: number, y: number): boolean;
  destroy(): void;
}

/**
 * Draws the headline as pieces of glass on a canvas that covers it. While all
 * pieces rest nothing is drawn and no frame is requested: the real text shows.
 *
 * @param colors of the back of a piece, and of a piece turned away from the light
 * @param onActive told when the canvas takes over from the text, and when it hands back
 */
export function createShatter(
  canvas: HTMLCanvasElement,
  heading: HTMLElement,
  colors: { back: string; shade: string },
  onActive: (active: boolean) => void,
): ShatterEngine | null {
  const ctx = canvas.getContext("2d");
  const origin = canvas.getBoundingClientRect();
  if (!ctx || !origin.width || !origin.height) return null;

  const ratio = Math.min(2, window.devicePixelRatio || 1);
  canvas.width = Math.round(origin.width * ratio);
  canvas.height = Math.round(origin.height * ratio);
  const em = parseFloat(getComputedStyle(heading).fontSize);
  const { pieces, sheets } = cut(heading, origin, em, ratio, colors);

  let frame = 0;
  let last = 0;
  let introTime = Infinity;
  let pointer: Point | null = null;
  let active = false;

  function tick(now: number) {
    // After a pause, such as a hidden tab, go on from where the pieces were. A frame may carry a time before wake().
    const dt = Math.min(0.033, Math.max(0, (now - last) / 1000));
    last = now;
    introTime += dt;
    let moving = introTime < INTRO + INTRO_STAGGER;
    for (const piece of pieces) moving = step(piece, dt) || moving;
    const broken = moving || pieces.some((p) => p.crack > 0);
    if (broken) draw();
    else ctx!.clearRect(0, 0, canvas.width, canvas.height);
    if (broken !== active) onActive((active = broken));
    frame = moving ? requestAnimationFrame(tick) : 0;
  }

  function wake() {
    if (frame) return;
    last = performance.now();
    frame = requestAnimationFrame(tick);
  }

  /** @returns whether the piece still changes */
  function step(piece: Shard, dt: number): boolean {
    const near = pointer ? clamp(1 - Math.hypot(piece.x - pointer[0], piece.y - pointer[1]) / (CRACK_RADIUS * em)) : 0;
    const wanted = near * near * (3 - 2 * near);
    const before = piece.crack;
    piece.crack += (wanted - piece.crack) * (1 - Math.exp(-dt * (wanted > piece.crack ? 16 : 3.5 / HEAL)));
    if (Math.abs(wanted - piece.crack) < 0.004) piece.crack = wanted;
    let moving = piece.crack !== before;

    if (piece.loose) {
      moving = true;
      const { offset, speed } = piece;
      piece.flight -= dt;
      let rest = true;
      for (let axis = 0; axis < 6; axis++) {
        if (piece.flight > 0) {
          speed[axis] *= Math.exp(-dt * (axis < 3 ? 2.2 : 0.7));
          if (axis === 1) speed[1] += 1.6 * em * dt;
        } else {
          speed[axis] += (-STIFFNESS * STIFFNESS * offset[axis] - 2 * STIFFNESS * speed[axis]) * dt;
        }
        offset[axis] += speed[axis] * dt;
        rest = rest && Math.abs(offset[axis]) < (axis < 3 ? 0.15 : 0.01) && Math.abs(speed[axis]) < (axis < 3 ? 4 : 0.1);
      }
      if (piece.flight <= 0 && piece.flight + dt > 0) {
        // Turn on to the nearest upright position instead of unwinding every spin.
        for (let axis = 3; axis < 6; axis++) offset[axis] -= Math.round(offset[axis] / (2 * Math.PI)) * 2 * Math.PI;
      }
      if (rest && piece.flight <= 0) {
        piece.loose = false;
        offset.fill(0);
        speed.fill(0);
      }
    }
    return moving;
  }

  function draw() {
    const g = ctx!;
    const starting = introTime < INTRO + INTRO_STAGGER;
    const flying = starting ? pieces.slice() : pieces.filter((p) => p.loose || p.crack > 0);
    g.setTransform(1, 0, 0, 1, 0, 0);
    g.globalAlpha = 1;
    g.clearRect(0, 0, canvas.width, canvas.height);
    if (!starting) {
      // Resting pieces: the text as a whole, with a hole for every piece that left.
      g.drawImage(sheets.text, 0, 0);
      g.globalCompositeOperation = "destination-out";
      g.setTransform(ratio, 0, 0, ratio, 0, 0);
      g.beginPath();
      for (const p of flying) trace(g, p.outline, p.x, p.y);
      g.fill();
      g.globalCompositeOperation = "source-over";
    }
    flying.sort((a, b) => a.offset[2] - b.offset[2]);
    for (const p of flying) drawPiece(g, p, starting);
    g.globalAlpha = 1;
  }

  function drawPiece(g: CanvasRenderingContext2D, p: Shard, starting: boolean) {
    const [r1, r2, r3, r4] = p.chance;
    let [x, y, z, turnX, turnY, turnZ] = p.offset;
    let alpha = 1;
    // 0 looks like plain text, 1 like loose glass.
    let glass = p.loose ? clamp((Math.abs(turnX) + Math.abs(turnY) + Math.hypot(x, y, z) / em) * 3) : 0;
    if (starting) {
      const t = clamp((introTime - (p.x / origin.width) * INTRO_STAGGER * 0.7 - r4 * INTRO_STAGGER * 0.3) / INTRO);
      const away = (1 - t) ** 3;
      const angle = r1 * 2 * Math.PI;
      x += Math.cos(angle) * (0.4 + r2 * 1.5) * em * away;
      y += (Math.sin(angle) * (0.3 + r3) - 0.25) * em * away;
      z += (r4 * 2.6 - 0.6) * em * away;
      turnX += (r2 - 0.5) * 11 * away;
      turnY += (r3 - 0.5) * 11 * away;
      turnZ += (r1 - 0.5) * 5 * away;
      alpha = clamp(t * 5);
      glass = Math.max(glass, clamp(away * 6));
    }
    if (p.crack > 0) {
      const angle = pointer ? Math.atan2(p.y - pointer[1], p.x - pointer[0]) + (r1 - 0.5) * 1.6 : r1 * 2 * Math.PI;
      x += Math.cos(angle) * CRACK_GAP * em * p.crack * (0.35 + r2 * 0.65);
      y += Math.sin(angle) * CRACK_GAP * em * p.crack * (0.35 + r3 * 0.65);
      turnX += (r2 - 0.5) * 0.9 * p.crack;
      turnY += (r3 - 0.5) * 0.9 * p.crack;
      turnZ += (r4 - 0.5) * 0.22 * p.crack;
      glass = Math.max(glass, p.crack * 0.8);
    }

    const [sx, cx, sy, cy, sz, cz] = [turnX, turnY, turnZ].flatMap((a) => [Math.sin(a), Math.cos(a)]);
    const scale = ratio * (CAMERA / Math.max(1, CAMERA - z / em));
    // The first two columns of turn z after y after x; the third is where the piece faces.
    g.setTransform(
      cz * cy * scale,
      sz * cy * scale,
      (cz * sy * sx - sz * cx) * scale,
      (sz * sy * sx + cz * cx) * scale,
      (p.x + x) * ratio,
      (p.y + y) * ratio,
    );
    const facing = cy * cx;
    const normal = [cz * sy * cx + sz * sx, sz * sy * cx - cz * sx, facing];
    const side = facing < 0 ? -1 : 1;
    const lit = side * (normal[0] * LIGHT[0] + normal[1] * LIGHT[1] + normal[2] * LIGHT[2]);
    const { sheet: s, left, top } = p;
    const paint = (from: HTMLCanvasElement, opacity: number) => {
      if (opacity <= 0.01) return;
      g.globalAlpha = opacity;
      g.drawImage(from, s.x, s.y, s.width, s.height, left, top, s.width / ratio, s.height / ratio);
    };
    paint(facing < 0 ? sheets.back : sheets.front, alpha * mix(1, 0.8 + 0.2 * clamp(lit), glass));
    if (facing >= 0) paint(sheets.shade, alpha * glass * clamp((0.95 - lit) * 1.5));
    paint(sheets.shine, alpha * glass * clamp((lit - 0.86) / 0.14) * 0.9);
    paint(sheets.edge, alpha * glass * 0.75);
  }

  return {
    intro() {
      introTime = 0;
      onActive((active = true));
      wake();
    },
    point(x, y) {
      pointer = [x, y];
      wake();
    },
    leave() {
      pointer = null;
      wake();
    },
    shatter(x, y) {
      if (introTime < INTRO + INTRO_STAGGER) return false;
      let hit = false;
      for (const piece of pieces) {
        const dx = piece.x - x;
        const dy = piece.y - y;
        const distance = Math.hypot(dx, dy) / (BLAST_RADIUS * em);
        // A ragged edge, or the hole would be a circle.
        if (distance > 0.75 + piece.chance[0] * 0.35) continue;
        hit = true;
        const power = (1.25 - distance * 0.7) * em;
        const angle = Math.atan2(dy, dx) + (piece.chance[1] - 0.5) * 1.1;
        const [, r2, r3, r4] = piece.chance;
        piece.loose = true;
        piece.flight = 0.45 + r4 * 0.45;
        piece.speed = [
          Math.cos(angle) * power * (1.2 + r2 * 2.2),
          Math.sin(angle) * power * (1.2 + r3 * 2.2) - 0.5 * em,
          power * (r4 * 4.2 - 0.6),
          (r3 - 0.5) * 22,
          (r2 - 0.5) * 22,
          (r4 - 0.5) * 9,
        ];
      }
      if (hit) wake();
      return hit;
    },
    destroy() {
      cancelAnimationFrame(frame);
      frame = 0;
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      if (active) onActive((active = false));
    },
  };
}

function cut(heading: HTMLElement, origin: DOMRect, em: number, ratio: number, colors: { back: string; shade: string }) {
  const [text, textCtx] = sheet(origin.width * ratio, origin.height * ratio);
  paintText(textCtx, heading, origin, ratio);
  textCtx.setTransform(1, 0, 0, 1, 0, 0);
  const ink = textCtx.getImageData(0, 0, text.width, text.height).data;
  textCtx.globalCompositeOperation = "source-in";
  textCtx.fillStyle = getComputedStyle(heading).getPropertyValue("--shatter-color").trim() || "#fff";
  textCtx.fillRect(0, 0, text.width, text.height);

  // Only the area around the text is cut; accents may reach out of the line box.
  const box = heading.getBoundingClientRect();
  const pad = 0.2 * em;
  const left = Math.max(0, box.left - origin.left - pad);
  const top = Math.max(0, box.top - origin.top - pad);
  const width = Math.min(origin.width - left, box.width + 2 * pad);
  const height = Math.min(origin.height - top, box.height + 2 * pad);

  const next = random(21);
  const pieces: Shard[] = [];
  let sheetX = 0;
  let sheetY = 0;
  let rowHeight = 0;
  const sheetWidth = Math.max(1024, text.width);
  for (const cell of shards(width, height, SHARD * em, IRREGULARITY)) {
    const xs = cell.map((p) => p[0] + left);
    const ys = cell.map((p) => p[1] + top);
    const x0 = Math.floor(Math.min(...xs) * ratio);
    const y0 = Math.floor(Math.min(...ys) * ratio);
    const w = Math.ceil(Math.max(...xs) * ratio) - x0;
    const h = Math.ceil(Math.max(...ys) * ratio) - y0;
    if (!hasInk(ink, text.width, text.height, x0, y0, w, h)) continue;
    const x = xs.reduce((a, b) => a + b) / xs.length;
    const y = ys.reduce((a, b) => a + b) / ys.length;
    if (sheetX + w + 2 > sheetWidth) {
      sheetX = 0;
      sheetY += rowHeight + 2;
      rowHeight = 0;
    }
    pieces.push({
      outline: cell.map((_, i) => [xs[i] - x, ys[i] - y] as const),
      x,
      y,
      sheet: { x: sheetX, y: sheetY, width: w, height: h },
      left: x0 / ratio - x,
      top: y0 / ratio - y,
      chance: [next(), next(), next(), next()],
      crack: 0,
      offset: [0, 0, 0, 0, 0, 0],
      speed: [0, 0, 0, 0, 0, 0],
      flight: 0,
      loose: false,
    });
    sheetX += w + 2;
    rowHeight = Math.max(rowHeight, h);
  }

  const [front, frontCtx] = sheet(sheetWidth, sheetY + rowHeight + 2);
  for (const p of pieces) {
    const { x, y, width: w, height: h } = p.sheet;
    frontCtx.save();
    frontCtx.setTransform(ratio, 0, 0, ratio, x - p.left * ratio, y - p.top * ratio);
    frontCtx.beginPath();
    trace(frontCtx, p.outline, 0, 0);
    frontCtx.clip();
    frontCtx.setTransform(1, 0, 0, 1, 0, 0);
    frontCtx.drawImage(text, Math.round((p.x + p.left) * ratio), Math.round((p.y + p.top) * ratio), w, h, x, y, w, h);
    frontCtx.restore();
  }
  const tinted = (color: string) => {
    const [canvas, ctx] = sheet(front.width, front.height);
    ctx.drawImage(front, 0, 0);
    ctx.globalCompositeOperation = "source-in";
    ctx.fillStyle = color;
    ctx.fillRect(0, 0, canvas.width, canvas.height);
    return canvas;
  };
  // Light caught by the rim: the outlines, kept only where there is ink.
  const [edge, edgeCtx] = sheet(front.width, front.height);
  edgeCtx.strokeStyle = "#fff";
  edgeCtx.lineWidth = 1.4;
  for (const p of pieces) {
    edgeCtx.setTransform(ratio, 0, 0, ratio, p.sheet.x - p.left * ratio, p.sheet.y - p.top * ratio);
    edgeCtx.beginPath();
    trace(edgeCtx, p.outline, 0, 0);
    edgeCtx.stroke();
  }
  edgeCtx.setTransform(1, 0, 0, 1, 0, 0);
  edgeCtx.globalCompositeOperation = "destination-in";
  edgeCtx.drawImage(front, 0, 0);

  const sheets: Sheets = { text, front, back: tinted(colors.back), shade: tinted(colors.shade), shine: tinted("#fff"), edge };
  return { pieces, sheets };
}

function hasInk(ink: Uint8ClampedArray, width: number, height: number, x0: number, y0: number, w: number, h: number) {
  for (let y = Math.max(0, y0); y < Math.min(height, y0 + h); y++) {
    for (let x = Math.max(0, x0); x < Math.min(width, x0 + w); x++) {
      if (ink[(y * width + x) * 4 + 3] > 8) return true;
    }
  }
  return false;
}
