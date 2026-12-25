import { act, render } from "@testing-library/react";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { ShatterTitle } from "./shatter-title";

const engine = { intro: vi.fn(), point: vi.fn(), leave: vi.fn(), shatter: vi.fn(), destroy: vi.fn() };
let onActive: (active: boolean) => void;
vi.mock("./shatter-engine", () => ({
  createShatter: (_canvas: unknown, _text: unknown, _colors: unknown, show: typeof onActive) => {
    onActive = show;
    return noCanvas ? null : engine;
  },
}));

let color: string;
let reduced: boolean;
let noCanvas: boolean;
let changeMotion: () => void;
let see: (...visible: boolean[]) => void;
let resize: () => void;
const disconnected = vi.fn();

beforeEach(() => {
  color = "rgba(0, 0, 0, 0)";
  reduced = false;
  noCanvas = false;
  vi.clearAllMocks();
  vi.stubGlobal("getComputedStyle", () => ({ color }));
  vi.stubGlobal("matchMedia", () => ({
    get matches() {
      return reduced;
    },
    addEventListener: (_: string, run: () => void) => (changeMotion = run),
    removeEventListener: disconnected,
  }));
  vi.stubGlobal(
    "ResizeObserver",
    class {
      constructor(run: () => void) {
        resize = run;
      }
      observe() {
        resize();
      }
      disconnect = disconnected;
    },
  );
  vi.stubGlobal(
    "IntersectionObserver",
    class {
      constructor(run: (entries: { isIntersecting: boolean }[]) => void) {
        see = (...visible) => run(visible.map((isIntersecting) => ({ isIntersecting })));
      }
      observe() {}
      disconnect = disconnected;
    },
  );
  Object.defineProperty(document, "fonts", { configurable: true, value: { ready: Promise.resolve() } });
});

afterEach(() => vi.unstubAllGlobals());

async function show() {
  const view = render(<ShatterTitle>TEST Hà Giang</ShatterTitle>);
  await act(async () => {});
  const area = view.container.firstElementChild as HTMLElement;
  return { ...view, area, state: () => area.dataset.state };
}

test("waits hidden until seen, plays once, then returns to text", async () => {
  const { state } = await show();
  expect(state()).toBe("waiting");
  see(true, false);
  expect(engine.intro).not.toHaveBeenCalled();
  see(false, true);
  onActive(true);
  expect(state()).toBe("glass");
  onActive(false);
  expect(state()).toBe("text");
  see(false);
  see(true);
  expect(engine.intro).toHaveBeenCalledTimes(1);
});

test("text that is already readable is not hidden for an entrance", async () => {
  color = "rgb(244, 250, 248)";
  const { state } = await show();
  see(true);
  expect(state()).toBe("text");
  expect(engine.intro).not.toHaveBeenCalled();
});

test("reduced motion from the start, or no canvas, leaves the plain text", async () => {
  reduced = true;
  const calm = await show();
  see(true);
  expect(calm.state()).toBe("text");
  calm.unmount();
  reduced = false;
  noCanvas = true;
  const old = await show();
  see(true);
  expect(old.state()).toBe("text");
  expect(engine.intro).not.toHaveBeenCalled();
});

test("reduced motion turned on halfway gives the plain text back", async () => {
  const { state } = await show();
  see(true);
  onActive(true);
  reduced = true;
  changeMotion();
  expect(state()).toBe("text");
  expect(engine.destroy).toHaveBeenCalled();
});

test("a new size halfway through gives the text back", async () => {
  const { area, state } = await show();
  see(true);
  onActive(true);
  Object.defineProperty(area, "clientWidth", { value: 500 });
  resize();
  expect(state()).toBe("text");
});

test("leaving the page stops the effect and its observers", async () => {
  const { unmount } = await show();
  unmount();
  expect(engine.destroy).toHaveBeenCalledTimes(1);
  expect(disconnected).toHaveBeenCalledTimes(3);
});
