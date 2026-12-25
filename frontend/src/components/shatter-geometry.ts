export type Point = readonly [x: number, y: number];

/** Same seed, same sequence: a headline breaks the same way on every rebuild. */
export function random(seed: number): () => number {
  let state = seed;
  return () => {
    state = (state + 0x6d2b79f5) | 0;
    let t = Math.imul(state ^ (state >>> 15), 1 | state);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/** The part of the polygon that is nearer to a than to b. */
function clip(polygon: Point[], a: Point, b: Point): Point[] {
  const nx = b[0] - a[0];
  const ny = b[1] - a[1];
  const limit = (b[0] ** 2 + b[1] ** 2 - a[0] ** 2 - a[1] ** 2) / 2;
  const side = (p: Point) => p[0] * nx + p[1] * ny - limit;
  return polygon.flatMap((p, i) => {
    const q = polygon[(i + 1) % polygon.length];
    const from = side(p);
    const to = side(q);
    const kept: Point[] = from <= 0 ? [p] : [];
    if (from <= 0 !== to <= 0) {
      const t = from / (from - to);
      kept.push([p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t]);
    }
    return kept;
  });
}

/**
 * Cuts a rectangle into irregular pieces without gaps or overlaps: the Voronoi
 * cells of a grid whose points were nudged. irregularity runs from 0, a plain
 * grid, to 1. Every other row is shifted, so cracks do not line up. Points stay
 * close to their own square, so two rows of neighbours are enough.
 */
export function shards(width: number, height: number, size: number, irregularity: number, seed = 7): Point[][] {
  const next = random(seed);
  const columns = Math.max(1, Math.round(width / size));
  const rows = Math.max(1, Math.round(height / size));
  const nudge = () => 0.5 + (next() - 0.5) * irregularity;
  const centers: Point[][] = Array.from({ length: rows }, (_, row) =>
    Array.from({ length: columns }, (_, column) => [
      ((column + nudge() + (row % 2 ? 0.25 : -0.25) * irregularity) * width) / columns,
      ((row + nudge()) * height) / rows,
    ]),
  );
  const cells: Point[][] = [];
  for (let row = 0; row < rows; row++) {
    for (let column = 0; column < columns; column++) {
      let cell: Point[] = [[0, 0], [width, 0], [width, height], [0, height]];
      for (let r = Math.max(0, row - 2); r <= Math.min(rows - 1, row + 2); r++) {
        for (let c = Math.max(0, column - 2); c <= Math.min(columns - 1, column + 2); c++) {
          if (r !== row || c !== column) cell = clip(cell, centers[row][column], centers[r][c]);
        }
      }
      cells.push(cell);
    }
  }
  return cells;
}
