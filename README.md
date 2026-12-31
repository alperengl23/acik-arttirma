# Açık Arttırma

**A two-player, face-to-face auction game for a single phone.** Put the phone on the table between you, bid on items from a category, fill your 5 slots, then argue about who built the better team.

**▶ Play in the browser:** https://alperengl23.github.io/acik-arttirma/ (no install, no account)

The game is in Turkish. It runs as a web page and as an Android app from the same code, on one shared phone or on two phones with an invite code.

| Categories | Bidding | Sold | Results |
|---|---|---|---|
| ![Category picker](screenshots/categories.png) | ![Duel screen](screenshots/duel.png) | ![Item sold](screenshots/sold.png) | ![Results](screenshots/results.png) |

On a wide screen the two players sit side by side instead of facing each other:

![Desktop layout](screenshots/desktop.png)

In **Secret Card** mode you only see a clue, and the card flips to reveal the item when it is sold:

![Secret Card mode](screenshots/secret-card.png)

When the game ends, both teams can be shared as a single image:

<img src="screenshots/share-card.png" alt="Shareable result card" width="360">

## How to play

- Both players start with **20 TL** of play money and **5 empty slots**.
- Items from the chosen category come up one by one. The player who has the first turn **must open** the item (1, 2 or 5 TL) and cannot pass.
- After that, players take turns: **raise** (+1, +2, +5) or **fold**. Whoever folds gives the item to the other player at the current price.
- You can spend all your money on a single item if you want.
- When one player runs out of money or fills their slots, the auction ends and the remaining items are handed out one by one for free: the player who still has money keeps an item or passes it to the opponent. If the opponent's slots are full, they must keep it. No item is wasted, so both teams always end up full.
- Every category has a question, for example *"If these superheroes fought, which team would win?"* Prices don't matter for the result: the players (or Claude, see below) decide which team answers the question better.
- **Secret Card mode:** the item's name is hidden behind a clue, and the card flips over the moment the item is sold. Many clues are deliberately misleading: an impressive-sounding clue such as *"Goalkeeper in Manchester City's title-winning squad"* can turn out to be the backup keeper, while some clues honestly point to a star, so you never know whether you are bidding on a star or a dud.

## Features

- **66 categories, 1,980 items** in 7 groups: sports, food, TV and film, celebrities, games, travel and a mixed group.
- **Balanced draws:** each game picks 10 of the 30 items in a category so that every strong item comes with an equally strong rival (Messi with Ronaldo, Jordan with LeBron) and every strength tier is represented.
- **Two modes:** Classic (55 categories) and Secret Card (20 categories with 600 hand-written clues, 9 of them shared with Classic). Secret Card has its own item lists, so the clues can be built around surprises: big names that disappointed and small names that turned out great.
- **Photos:** about 1,030 items in 44 categories (people, food, places, animals, cars...) are shown with a freely licensed photo from Wikimedia Commons in a round frame; footballers in *World stars* also get an SVG jersey badge in their national colours. Every photo was checked by hand, and credits are listed in the game under "Fotoğraf kaynakları" and in [`img/CREDITS.md`](img/CREDITS.md). TV series, films, cartoon characters, games and apps have no photos because their artwork is copyrighted.
- **Auction atmosphere:** cards slide in and flip, a gavel comes down on every sale, a "one, two, three" countdown runs on timed games, and confetti closes the game. Sounds are generated with the Web Audio API, so the game ships no audio files.
- **One phone, two players:** the top half of the screen is rotated 180° for the player across the table. On desktop, or when a phone or tablet is turned sideways, the halves sit side by side.
- **Remote play with an invite code:** two phones stay in sync through Firebase Realtime Database, used directly over its REST and streaming API (no SDK, no custom server). A room stores the setup and a numbered, write-once move list; both phones replay the same moves, so a player who loses connection simply re-reads the list and continues. Access rules are in [`firebase/kurallar.json`](firebase/kurallar.json).
- **Ad-free:** no ads, no accounts, no tracking. Single-phone play works offline. Every launch starts fresh on the main menu with empty name fields; only the sound setting is remembered.
- **Shareable result card:** one tap draws both teams, the category and its question on a 1080×1350 image and opens the phone's share menu (WhatsApp, Instagram...). On a computer the image is downloaded instead.
- **AI judge:** the results screen copies a ready-made judging prompt to paste into Claude. The [claude.ai variant](variants/claude-artifact.html) runs the judge inside the page.

## Technical notes

- **Plain HTML, CSS and JavaScript** in a single file ([`index.html`](index.html)), no framework, no build step, no dependencies. The whole game, including all category data, is about 390 KB; the photos are separate small JPEG files.
- **Balanced selection (`pickBalanced`):** every category list is stored ordered from strongest to weakest, and consecutive items form an evenly matched pair. The 15 pairs are split into 5 tiers and one random pair is drawn from each tier, so a game always has 2 very strong, 2 strong, 2 average, 2 weak and 2 very weak items. The rule was checked over 41,000 simulated draws.
- **Game rules as state:** each item ("lot") has a price, a current holder, whose turn it is and a bid history (for undo). A player stays in the auction while they have an empty slot and at least 1 TL (`canAct`); once one of them drops out, the remaining items are distributed for free (keep or pass, forced keep when the opponent is full), so all ten items always end up in a slot.
- **Result card on a canvas:** the share image is drawn with the Canvas 2D API (no screenshot library); long names shrink to fit before they are ever cut off. It is shared with the Web Share API when available.
- **Animations without a library:** the deal and flip effects are CSS 3D transforms (`perspective` + `rotateX/rotateY`) that run only when a new item arrives or an item is sold; confetti is a small self-removing `<canvas>`. All motion is switched off for users who prefer reduced motion.
- **Responsive duel layout:** a CSS grid with one half rotated 180° on phones; a media query (landscape, at least 480px wide) switches to a side-by-side layout without rotation, with a compact variant for short phone screens. Long questions and clues are never cut off: if a half overflows, its text is scaled down in two steps.
- **Android app ([`android/`](android)):** a Kotlin `WebView` wrapper around the same `index.html` (bundled as an asset, so it works offline). A small JavaScript bridge gives the page native features: copying to the clipboard, vibration, the system back button and sharing the result card (the WebView cannot use the Web Share API, so the image is handed to the app, saved to its cache and shared through a `FileProvider`). Edge-to-edge insets are handled natively and the page's own safe-area padding is switched off to avoid double spacing.
- **claude.ai variant ([`variants/claude-artifact.html`](variants/claude-artifact.html)):** a desktop-first version published as a Claude artifact, where the judge asks Claude directly through the artifact runtime and shows a winner, a score per team and a short explanation.

## Project structure

```
index.html                    the game (served by GitHub Pages)
android/                      Android Studio project (Kotlin, WebView)
  app/src/main/assets/        copy of index.html bundled into the app
variants/claude-artifact.html claude.ai version with the in-page AI judge
screenshots/                  images used in this README
```

## Running it

- **Web:** open `index.html` in any modern browser, or use the live link above.
- **Android:** open the `android/` folder in Android Studio and run it, or build from the command line with `./gradlew assembleDebug` (needs the Android SDK; the APK ends up in `app/build/outputs/apk/debug/`). After changing `index.html`, copy it to `android/app/src/main/assets/index.html`.

## Development

Designed and built by [@alperengl23](https://github.com/alperengl23), with [Claude Code](https://claude.com/claude-code) as an AI pair programmer.

Planned next: a Google Play release, an in-app AI judge through the Claude API (with a small server so no API key ships in the app), and more Secret Card categories.

## Privacy

The game collects no personal data: no accounts, ads, analytics or network requests. See the [privacy policy](https://alperengl23.github.io/acik-arttirma/privacy.html).

## License

[MIT](LICENSE)

---

## Türkçe özet

**Açık Arttırma**, tek telefonda karşılıklı oynanan iki kişilik bir açık arttırma oyunu. Telefonu ikinizin arasına koyuyorsunuz, seçtiğiniz kategoriden gelen ürünler için sırayla teklif veriyorsunuz. Herkesin 20 TL'si ve 5 slotu var; istersen bütün paranı tek ürüne verebilirsin, biri parasını bitirince kalan ürünler para ödenmeden dağıtılır: parası olan alır ya da rakibine bırakır, hiçbir ürün boşa gitmez. Sonunda kategorinin sorusuna göre ("Savaşsalar hangi takım kazanır?" gibi) kimin daha iyi takım kurduğunu tartışıyorsunuz ya da Claude'a soruyorsunuz.

- **Hemen oyna:** https://alperengl23.github.io/acik-arttirma/
- 66 kategori, 1.980 ürün, her oyunda dengeli 10 ürün (her güçlü ürünün denk bir rakibi de gelir)
- **Gizli Kart modu:** Ürünün adı yerine bir ipucu görürsün, ürün satılınca kart döner (20 kategori, 600 ipucu). İpuçlarının çoğu ters köşe: kulağa büyük gelen bir ipucunun altından zayıf bir ürün çıkabilir, bazıları da gerçekten yıldızı anlatır, yani teklif verirken ne aldığını bilemezsin
- Yaklaşık 1.030 üründe serbest lisanslı (Wikimedia Commons) fotoğraf
- Oyun sonunda iki takımı tek görselde paylaşma (WhatsApp, Instagram...)
- Kart açılma ve dönme animasyonları, tokmak, "bir, iki, üç" geri sayımı ve konfeti
- Telefon dikken karşılıklı, yan çevrilince ya da bilgisayarda yan yana düzen
- **Takas turu** (isteğe bağlı): oyunun sonunda herkes gizlice rakibinden bir ürün ister, bir ürününü korur ve karşılığında vereceğini seçer; seçimler aynı anda açılır
- Davet koduyla iki telefondan uzaktan oyun; internet kopunca kaldığı yerden devam eder
- Reklam yok, hesap yok; tek telefonda internetsiz çalışır
- İnternetsiz çalışan Android uygulaması (`android/` klasörü)
- Tek dosyalık HTML/CSS/JavaScript, hiçbir kütüphane kullanılmadan
- Hiçbir kişisel veri toplanmaz: [gizlilik politikası](https://alperengl23.github.io/acik-arttirma/privacy.html)
