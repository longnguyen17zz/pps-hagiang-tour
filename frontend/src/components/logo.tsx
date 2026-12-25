/** Hà Giang's outline as a folded map, with the road north to Lũng Cú. Outline simplified from Natural Earth (public domain). */
export function LogoMark({ size = 48, onDark = false }: { size?: number; onDark?: boolean }) {
  const [outer, middle] = onDark ? ["#8fd3c5", "#2f8f83"] : ["#0f4c4a", "#2a8a80"];
  return (
    <svg viewBox="2 2 92 92" width={size} height={size} aria-hidden="true">
      <path fill={outer} d="M34.8 90.9 29.4 84.9 23.2 87.1 23.0 79.9 14.6 73.5 12.5 63.7 15.1 61.5 7.2 53.5 20.2 42.9 22.5 45.1 31.1 43.6 32.8 42.0zM70.2 4.1 74.7 9.5 79.5 11.3 86.1 19.5 86.5 23.7 83.4 30.3 79.6 30.9 70.4 40.8 80.9 47.4 88.7 60.8 73.6 60.2 62.5 56.9 58.2 67.2 60.5 11.5 60.9 11.3 63.9 12.3z" />
      <path fill={middle} d="M58.2 67.2 53.7 78.1 46.7 79.0 45.6 84.6 40.1 91.8 34.8 90.9 34.8 90.9 32.8 42.0 38.4 36.5 36.7 24.6 41.0 22.1 41.6 18.9 46.0 19.6 54.5 13.9 60.5 11.5z" />
      <path fill="none" stroke="#f7c52b" strokeWidth="5" strokeLinecap="round" d="M41.9 82.2C41.9 80.8 40.5 77.1 41.6 73.4C42.6 69.8 47.2 65.1 48.3 60.2C49.5 55.4 48.8 48.1 48.3 44.1C47.9 40.1 45.3 39.1 45.6 36.0C46.0 33.0 47.9 28.0 50.4 25.8C52.8 23.6 58.0 23.9 60.5 22.8C63.0 21.7 63.6 20.8 65.2 19.2C66.9 17.6 69.5 14.3 70.3 13.3" />
      <circle cx="70.3" cy="13.3" r="5" fill="#fff" stroke="#f7c52b" strokeWidth="3.5" />
    </svg>
  );
}
