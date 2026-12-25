import { LogoMark } from "@/components/logo";
import { ShatterTitle } from "@/components/shatter-title";
import styles from "./page.module.css";

export default function Home() {
  return (
    <main className={styles.main}>
      <header className={styles.brand}>
        <LogoMark onDark />
        <span>Hà Giang Atlas</span>
      </header>
      <ShatterTitle
        below={
          <div className={styles.about}>
            <p className={styles.tagline}>Bản đồ và cẩm nang Hà Giang</p>
            <p className={styles.tagline} lang="en">
              Map and guide to Hà Giang
            </p>
            <p>Trang đang được xây dựng.</p>
            <p lang="en">This site is under construction.</p>
          </div>
        }
      >
        Hà Giang Atlas
      </ShatterTitle>
    </main>
  );
}
