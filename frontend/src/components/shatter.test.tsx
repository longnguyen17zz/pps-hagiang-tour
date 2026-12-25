import { render, screen } from "@testing-library/react";
import { expect, test } from "vitest";
import { shards, type Point } from "./shatter-geometry";
import { ShatterTitle } from "./shatter-title";

const area = (cell: Point[]) =>
  Math.abs(cell.reduce((sum, [x, y], i) => sum + x * cell[(i + 1) % cell.length][1] - cell[(i + 1) % cell.length][0] * y, 0)) / 2;

function contains(cell: Point[], [x, y]: Point): boolean {
  const sides = cell.map(([ax, ay], i) => {
    const [bx, by] = cell[(i + 1) % cell.length];
    return (bx - ax) * (y - ay) - (by - ay) * (x - ax);
  });
  return sides.every((s) => s > 0) || sides.every((s) => s < 0);
}

test.each([
  [600, 120, 15, 0.85],
  [300, 300, 20, 1],
  [90, 400, 13, 0],
  [10, 10, 50, 0.5],
])("pieces of %i x %i fill it without gaps or overlaps", (width, height, size, irregularity) => {
  const cells = shards(width, height, size, irregularity);
  expect(cells.reduce((sum, cell) => sum + area(cell), 0)).toBeCloseTo(width * height, 3);
  for (let i = 0; i < 200; i++) {
    const point: Point = [((i * 0.618034) % 1) * width, ((i * 0.754878) % 1) * height];
    expect(cells.filter((cell) => contains(cell, point)).length).toBeLessThanOrEqual(1);
  }
});

test("pieces are irregular, and the same every time", () => {
  const cells = shards(400, 100, 20, 0.85);
  expect(shards(400, 100, 20, 0.85)).toEqual(cells);
  expect(new Set(cells.map((cell) => cell.length)).size).toBeGreaterThan(2);
});

/** jsdom has no canvas and no observers, like a very old browser. */
test("the headline is real, visible text without canvas support", () => {
  const { container } = render(<ShatterTitle below={<p>TEST below</p>}>TEST Hà Giang</ShatterTitle>);
  expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("TEST Hà Giang");
  expect(screen.getByText("TEST below")).toBeTruthy();
  expect(container.querySelector("canvas")!.getAttribute("aria-hidden")).toBe("true");
  expect((container.firstElementChild as HTMLElement).dataset.state).toBe("text");
});
