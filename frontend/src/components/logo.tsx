/** A folded map whose upper edge is a mountain range; the yellow line is the road. */
export function LogoMark({ size = 40, onDark = false }: { size?: number; onDark?: boolean }) {
  const [outer, middle] = onDark ? ["#8fd3c5", "#4fa898"] : ["#0f4c4a", "#2a8a80"];
  return (
    <svg viewBox="0 0 96 96" width={size} height={size} aria-hidden="true">
      <path fill={outer} d="M8 46 34 14v58L8 86zM62 42 88 24v48L62 86z" />
      <path fill={middle} d="m34 14 28 28v44L34 72z" />
      <path fill="none" stroke="#f7c52b" strokeWidth="5" d="M8 70c14-20 20-8 30-12s16 12 26 4 14-16 24-12" />
    </svg>
  );
}
