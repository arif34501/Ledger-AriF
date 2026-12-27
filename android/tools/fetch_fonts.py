"""Download the two Google Fonts used by index.html so the APK looks the same offline."""
import pathlib, re, sys, urllib.request

root = pathlib.Path(__file__).resolve().parents[2]
html = (root / "index.html").read_text(encoding="utf-8")
css_url = re.search(r'href="(https://fonts\.googleapis\.com/css2[^"]+)"', html).group(1).replace("&amp;", "&")
# A modern browser user agent makes Google return woff2 files.
ua = {"User-Agent": "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124 Mobile Safari/537.36"}

def get(url):
    return urllib.request.urlopen(urllib.request.Request(url, headers=ua), timeout=60).read()

out = root / "android/app/src/main/assets/fonts"
out.mkdir(parents=True, exist_ok=True)
css = get(css_url).decode("utf-8")
urls = sorted(set(re.findall(r"url\((https://fonts\.gstatic\.com/[^)]+\.woff2)\)", css)))
if not urls:
    sys.exit("No woff2 fonts found")
for n, url in enumerate(urls):
    (out / f"f{n}.woff2").write_bytes(get(url))
    css = css.replace(url, f"https://appassets.androidplatform.net/fonts/f{n}.woff2")
(out / "fonts.css").write_text(css, encoding="utf-8")
print(f"Saved {len(urls)} font files")
