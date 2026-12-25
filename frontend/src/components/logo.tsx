import Image from "next/image";

/**
 * Hà Giang's outline with a road leading to a map pin.
 * Decorative: always shown next to the site name. Outline simplified from Natural Earth (public domain).
 */
export function LogoMark({ height = 64, onDark = false }: { height?: number; onDark?: boolean }) {
  return (
    <Image
      src={onDark ? "/brand/logo-dark.svg" : "/brand/logo-light.svg"}
      alt=""
      width={Math.round((height * 870) / 1150)}
      height={height}
      loading="eager"
    />
  );
}
