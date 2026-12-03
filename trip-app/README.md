# מסע לרבי – אפליקציה

- `web/` – האפליקציה המלאה (כל הטקסטים והסריקות בפנים) – נארזת בתוך ה‑APK.
- `android/` – מעטפת אנדרואיד (WebView). נבנית אוטומטית ב‑GitHub Actions (`build-trip-apk.yml`) ומפורסמת ב‑Releases כ‑`MasaLaRebbe.apk`.
- `../docs/family/` – דף אינטרנט להתכתבות בלבד, להורים (מתפרסם דרך GitHub Pages: `/family/`).
- הצ׳אט מוצפן (AES‑GCM) ועובר דרך ntfy.sh; הנושא והמפתח נגזרים מקוד החיבור החד־פעמי.
