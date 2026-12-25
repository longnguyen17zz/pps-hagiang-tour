import Image from "next/image";

/**
 * A trip map in the shape of Hà Giang: the loop road, its stops and a pin at Lũng Cú.
 * Decorative: always shown next to the site name. Outline simplified from Natural Earth (public domain).
 */
export function LogoMark({ height = 72, onDark = false }: { height?: number; onDark?: boolean }) {
  // Small sizes have thicker lines and fewer details.
  const small = height < 120;
  return (
    <Image
      src={`/brand/logo-${onDark ? "dark" : "light"}${small ? "-small" : ""}.svg`}
      alt=""
      width={Math.round((height * 900) / (small ? 1155 : 1070))}
      height={height}
      loading="eager"
    />
  );
}
