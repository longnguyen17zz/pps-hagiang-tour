"use client";

import { useEffect, useRef, type ReactNode } from "react";
import { createShatter, type ShatterEngine } from "./shatter-engine";
import styles from "./shatter-title.module.css";

interface Props {
  /** Plain text; line breaks may come from the layout. */
  children: string;
  /** Color of the back of flying pieces. */
  accent?: string;
  /** Color of pieces turned away from the light. */
  shade?: string;
  /** Shown under the headline, inside the area the pieces fly over. */
  below?: ReactNode;
}

/**
 * The page headline as glass: pieces assemble when it scrolls into view, crack
 * under the pointer, and burst on click or tap before they join again. It stays
 * a real h1 for search engines and screen readers. People who prefer reduced
 * motion, and browsers without canvas, simply get the text.
 */
export function ShatterTitle({ children, accent = "#f7c52b", shade = "#5fb3a3", below }: Props) {
  const stage = useRef<HTMLDivElement>(null);
  const heading = useRef<HTMLHeadingElement>(null);
  const canvas = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const area = stage.current!;
    const text = heading.current!;
    const still = window.matchMedia?.("(prefers-reduced-motion: reduce)");
    let engine: ShatterEngine | null = null;
    let introduced = false;
    let visible = false;
    let gone = false;
    let size = "";

    const show = (active: boolean) => (area.dataset.state = active ? "glass" : "text");

    const hiddenByCss = () => /^(transparent|rgba\(.*, 0\))$/.test(getComputedStyle(text).color);

    function build() {
      if (gone) return;
      // A slow connection: the text is already being read, so do not hide it for an entrance.
      if (!hiddenByCss()) introduced = true;
      engine?.destroy();
      engine = null;
      show(false);
      if (!still || still.matches) return;
      engine = createShatter(canvas.current!, text, { back: accent, shade }, show);
      if (engine && !introduced) {
        // Not reached yet: keep the text hidden until its entrance.
        area.dataset.state = "waiting";
        start();
      }
    }
    function start() {
      if (!engine || introduced || !visible) return;
      introduced = true;
      engine.intro();
    }
    const at = (event: PointerEvent | MouseEvent) => {
      const box = canvas.current!.getBoundingClientRect();
      return [event.clientX - box.left, event.clientY - box.top] as const;
    };
    const move = (event: PointerEvent) => event.pointerType !== "touch" && engine?.point(...at(event));
    const leave = () => engine?.leave();
    const click = (event: MouseEvent) => {
      // Links and buttons in the area keep working as usual.
      if (!(event.target as Element).closest("a, button")) engine?.shatter(...at(event));
    };

    if (typeof ResizeObserver === "undefined" || typeof IntersectionObserver === "undefined") {
      show(false);
      return;
    }
    const resized = new ResizeObserver(() => {
      const now = `${area.clientWidth}x${area.clientHeight}x${text.clientHeight}`;
      if (now === size) return;
      size = now;
      build();
    });
    const seen = new IntersectionObserver(
      (entries) => {
        visible = entries[entries.length - 1].isIntersecting;
        start();
      },
      // Not a share of the headline: a tall one on a short screen would never reach it.
      { rootMargin: "0px 0px -10% 0px" },
    );
    void document.fonts.ready.then(() => {
      if (gone) return;
      resized.observe(area);
      seen.observe(text);
    });
    still?.addEventListener("change", build);
    area.addEventListener("pointermove", move);
    area.addEventListener("pointerleave", leave);
    area.addEventListener("click", click);
    return () => {
      gone = true;
      resized.disconnect();
      seen.disconnect();
      still?.removeEventListener("change", build);
      area.removeEventListener("pointermove", move);
      area.removeEventListener("pointerleave", leave);
      area.removeEventListener("click", click);
      engine?.destroy();
    };
  }, [accent, shade, children]);

  return (
    <div ref={stage} className={styles.stage}>
      <h1 ref={heading} className={styles.heading}>
        {children}
      </h1>
      {below}
      <canvas ref={canvas} className={styles.canvas} aria-hidden="true" />
    </div>
  );
}
