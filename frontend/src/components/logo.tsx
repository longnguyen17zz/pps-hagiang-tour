import Image from "next/image";

/**
 * An illustrated map in the shape of Hà Giang. Decorative: always shown next to the site name.
 * Outline simplified from Natural Earth (public domain). Small sizes use the flat mark in app/icon.svg.
 */
export function LogoMark({ height = 72, onDark = false }: { height?: number; onDark?: boolean }) {
  return (
    <Image
      src={onDark ? "/brand/logo-dark.svg" : "/brand/logo-light.svg"}
      alt=""
      width={Math.round((height * 930) / 1115)}
      height={height}
      loading="eager"
    />
  );
}
