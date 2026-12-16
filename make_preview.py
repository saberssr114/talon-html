#!/usr/bin/env python3
"""Build README.preview.html: a single self-contained HTML file for the README.

Every local image (banners, themes, palette, flags, logo, animated GIF) and every
shields.io badge is embedded as a base64 data URI, and the markdown is rendered
in the browser by the bundled marked.js. Open the result by double-clicking it;
it needs no server, no internet connection and no docs/assets folder next to it.

Usage:
    python F:\\bm-build\\android-compose\\docs\\make_preview.py
"""

from __future__ import annotations

import base64
import json
import mimetypes
import os
import re
import sys
import urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
README = os.path.join(ROOT, "README.md")
OUT = os.path.join(ROOT, "README.preview.html")
MARKED = os.path.join(HERE, "vendor", "marked.min.js")

IMAGE_RE = re.compile(r'(?:src|srcset)="([^"]+)"')


def data_uri_from_file(path: str) -> str:
    mime = mimetypes.guess_type(path)[0] or "application/octet-stream"
    if path.lower().endswith(".svg"):
        mime = "image/svg+xml"
    with open(path, "rb") as fh:
        return f"data:{mime};base64," + base64.b64encode(fh.read()).decode("ascii")


def data_uri_from_url(url: str) -> str | None:
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (TALON README preview)"})
        with urllib.request.urlopen(req, timeout=20) as resp:
            body = resp.read()
            mime = (resp.headers.get("Content-Type") or "image/svg+xml").split(";")[0].strip()
        return f"data:{mime};base64," + base64.b64encode(body).decode("ascii")
    except Exception as exc:  # offline? keep the remote URL so it still works online
        print(f"  warning: could not embed {url}: {exc}", file=sys.stderr)
        return None


def collect_assets(markdown: str) -> dict[str, str]:
    refs = sorted(set(IMAGE_RE.findall(markdown)))
    assets: dict[str, str] = {}
    for ref in refs:
        if ref.startswith(("data:", "#")):
            continue
        if ref.startswith("http://") or ref.startswith("https://"):
            uri = data_uri_from_url(ref)
            if uri:
                assets[ref] = uri
            continue
        path = os.path.normpath(os.path.join(ROOT, ref))
        if not os.path.isfile(path):
            print(f"  warning: missing local image {ref}", file=sys.stderr)
            continue
        assets[ref] = data_uri_from_file(path)
        print(f"  embedded {ref} ({os.path.getsize(path):,} bytes)")
    return assets


CSS = r"""
:root {
  color-scheme: light dark;
  --bg: #ffffff;
  --fg: #1f2328;
  --muted: #59636e;
  --border: #d1d9e0;
  --subtle: #f6f8fa;
  --code-bg: rgba(175, 184, 193, 0.2);
  --link: #0969da;
  --red: #ff3b4d;
  --dot: rgba(31, 35, 40, 0.12);
  --row-hover: #fff1f2;
  --shadow: 0 1px 0 rgba(31, 35, 40, 0.04);
}
@media (prefers-color-scheme: dark) {
  :root {
    --bg: #0d1117;
    --fg: #e6edf3;
    --muted: #9198a1;
    --border: #3d444d;
    --subtle: #151b23;
    --code-bg: rgba(101, 108, 118, 0.35);
    --link: #4493f8;
    --dot: rgba(255, 255, 255, 0.08);
    --row-hover: #1b1116;
    --shadow: 0 1px 0 rgba(255, 255, 255, 0.02);
  }
}
* { box-sizing: border-box; }
html { -webkit-text-size-adjust: 100%; background: var(--bg); }
body {
  margin: 0;
  background: transparent;
  color: var(--fg);
  font: 16px/1.5 -apple-system, BlinkMacSystemFont, "Segoe UI", "Noto Sans", Helvetica, Arial, sans-serif, "Apple Color Emoji", "Segoe UI Emoji";
  word-wrap: break-word;
  overflow-x: hidden;
}
@media (prefers-reduced-motion: no-preference) { html { scroll-behavior: smooth; } }

/* animated background + scroll progress */
#progress {
  position: fixed; top: 0; left: 0; right: 0; height: 3px; z-index: 60;
  background: linear-gradient(90deg, #ff3b4d, #ff7a59 65%, #ffb86b);
  box-shadow: 0 0 14px rgba(255, 59, 77, 0.55);
  transform: scaleX(0); transform-origin: 0 50%;
  pointer-events: none;
}
.bg-dots {
  position: fixed; inset: 0; z-index: 0; pointer-events: none;
  background-image: radial-gradient(circle, var(--dot) 1.25px, transparent 1.6px);
  background-size: 28px 28px;
  animation: dotsDrift 26s linear infinite;
}
@keyframes dotsDrift { to { background-position: 28px 28px; } }

.markdown-body { max-width: 1012px; margin: 0 auto; padding: 32px 24px 64px; position: relative; z-index: 1; }
.markdown-body > *:first-child { margin-top: 0 !important; }
h1, h2, h3, h4 { font-weight: 600; line-height: 1.25; margin-top: 24px; margin-bottom: 16px; }
h2 { font-size: 1.5em; padding-bottom: .3em; border-bottom: 1px solid var(--border); position: relative; }
h2::after {
  content: ""; position: absolute; left: 0; bottom: -1px; height: 2px; width: 0;
  border-radius: 2px; background: linear-gradient(90deg, #ff3b4d, #ff8a5c);
  transition: width .7s cubic-bezier(.2, .7, .2, 1) .1s;
}
h2.in::after { width: 64px; }
h2.in:hover::after { width: 100%; }
h3 { font-size: 1.25em; }
p, blockquote, ul, ol, dl, table, pre, details { margin-top: 0; margin-bottom: 16px; }
a { color: var(--link); text-decoration: none; transition: color .2s ease; }
a:hover { text-decoration: underline; }
img { max-width: 100%; height: auto; border-style: none; vertical-align: middle; }
p img { display: inline-block; }
hr { height: .25em; padding: 0; margin: 24px 0; background-color: var(--border); border: 0; }
code, pre {
  font-family: ui-monospace, SFMono-Regular, "SF Mono", Menlo, Consolas, "Liberation Mono", monospace;
  font-size: 85%;
}
code { padding: .2em .4em; margin: 0; background-color: var(--code-bg); border-radius: 6px; }
pre { padding: 16px; overflow: auto; line-height: 1.45; background-color: var(--subtle); border-radius: 6px; }
pre code { display: inline; padding: 0; margin: 0; overflow: visible; line-height: inherit; background: transparent; border: 0; font-size: 100%; white-space: pre; }
table { border-spacing: 0; border-collapse: collapse; display: block; width: max-content; max-width: 100%; overflow: auto; }
table th { font-weight: 600; }
table th, table td { padding: 6px 13px; border: 1px solid var(--border); }
table tr { background-color: var(--bg); border-top: 1px solid var(--border); }
table tr:nth-child(2n) td { background-color: var(--subtle); }
table tr { transition: background-color .2s ease; }
table tr:hover td { background-color: var(--row-hover); }
table img { vertical-align: middle; }
blockquote { padding: 0 1em; color: var(--muted); border-left: .25em solid var(--border); }
blockquote > :first-child { margin-top: 0; }
blockquote > :last-child { margin-bottom: 0; }
details { display: block; }
details > summary {
  cursor: pointer; padding: 6px 0 6px 24px; position: relative; list-style: none;
  transition: color .2s ease;
}
details > summary::-webkit-details-marker { display: none; }
details > summary::before {
  content: "\25B8"; position: absolute; left: 2px; top: 6px; color: var(--muted);
  transition: transform .25s cubic-bezier(.2, .7, .2, 1), color .25s ease;
}
details[open] > summary::before { transform: rotate(90deg); color: var(--red); }
details > summary:hover { color: var(--red); }
details[open] > :not(summary) { animation: fadeUp .35s ease both; }
@keyframes fadeUp { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
sub { font-size: 75%; line-height: 0; }
img[alt="TALON logo"] { border-radius: 12px; }
.footer-note {
  max-width: 1012px; margin: 0 auto; padding: 12px 24px 28px;
  color: var(--muted); font-size: 12px; border-top: 1px solid var(--border);
  position: relative; z-index: 1;
}

/* entrance + scroll-reveal animation */
#content > p:first-child { animation: heroIn .95s cubic-bezier(.2, .7, .2, 1) both; }
@keyframes heroIn { from { opacity: 0; transform: translateY(18px) scale(.985); } to { opacity: 1; transform: none; } }
#content > p:nth-child(2) img { animation: badgeIn .55s cubic-bezier(.2, .7, .2, 1) both; }
#content > p:nth-child(2) img:nth-child(1) { animation-delay: .25s; }
#content > p:nth-child(2) img:nth-child(2) { animation-delay: .32s; }
#content > p:nth-child(2) img:nth-child(3) { animation-delay: .39s; }
#content > p:nth-child(2) img:nth-child(4) { animation-delay: .46s; }
#content > p:nth-child(2) img:nth-child(5) { animation-delay: .53s; }
#content > p:nth-child(2) img:nth-child(6) { animation-delay: .60s; }
#content > p:nth-child(2) img:nth-child(7) { animation-delay: .67s; }
@keyframes badgeIn { from { opacity: 0; transform: translateY(9px) scale(.92); } to { opacity: 1; transform: none; } }

.reveal {
  transition: opacity .65s cubic-bezier(.2, .7, .2, 1) var(--reveal-delay, 0ms),
              transform .65s cubic-bezier(.2, .7, .2, 1) var(--reveal-delay, 0ms);
}
.js .reveal { opacity: 0; transform: translateY(20px); }
.js .reveal.in { opacity: 1; transform: none; }

/* hover motion on artwork + download cards */
#content > p > img, #content > p > picture > img {
  transition: transform .45s cubic-bezier(.2, .7, .2, 1);
}
#content > p > img:hover, #content > p > picture > img:hover { transform: scale(1.012); }
#content a[download] img {
  border-radius: 22px;
  transition: transform .4s cubic-bezier(.2, .7, .2, 1), filter .4s cubic-bezier(.2, .7, .2, 1);
}
#content a[download]:hover img {
  transform: translateY(-6px) scale(1.02);
  filter: drop-shadow(0 16px 24px rgba(255, 59, 77, 0.30));
}
#content a[download]:active img { transform: translateY(-1px) scale(.995); }

@media (prefers-reduced-motion: reduce) {
  html { scroll-behavior: auto; }
  *, *::before, *::after { animation-duration: .001ms !important; animation-iteration-count: 1 !important; transition-duration: .001ms !important; }
  .js .reveal { opacity: 1 !important; transform: none !important; }
  .bg-dots { animation: none !important; }
  #content a[download]:hover img, #content > p > img:hover, #content > p > picture > img:hover { transform: none !important; }
}
@media print {
  .bg-dots, #progress { display: none !important; }
  .js .reveal { opacity: 1 !important; transform: none !important; }
}
"""

SHELL = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>TALON — README preview</title>
<script>document.documentElement.classList.add('js');</script>
<style>__CSS__</style>
</head>
<body>
<div id="progress" aria-hidden="true"></div>
<div class="bg-dots" aria-hidden="true"></div>
<article id="content" class="markdown-body">
<noscript>This preview needs JavaScript enabled to render the markdown.</noscript>
</article>
<p class="footer-note">Self-contained preview of README.md — all __COUNT__ images/GIF/badges are embedded in this file. Regenerate with docs/make_preview.py.</p>
<script>__MARKED__</script>
<script>
(function () {
  var README = __README__;
  var ASSETS = __ASSETS__;
  if (!window.marked) {
    document.getElementById('content').innerHTML = '<pre>' + README.replace(/[&<>]/g, function (c) { return {'&':'&amp;','<':'&lt;','>':'&gt;'}[c]; }) + '</pre>';
    return;
  }
  var html = window.marked.parse(README, { gfm: true, breaks: false });
  var box = document.createElement('div');
  box.innerHTML = html;
  function resolve(ref) {
    if (!ref) return ref;
    if (ASSETS[ref]) return ASSETS[ref];
    if (ASSETS[ref.replace(/^\\.\\//, '')]) return ASSETS[ref.replace(/^\\.\\//, '')];
    return ref;
  }
  box.querySelectorAll('img[src]').forEach(function (img) { img.src = resolve(img.getAttribute('src')); });
  box.querySelectorAll('source[srcset]').forEach(function (s) { s.srcset = resolve(s.getAttribute('srcset')); });
  var content = document.getElementById('content');
  content.innerHTML = '';
  while (box.firstChild) content.appendChild(box.firstChild);

  // Scroll-reveal: top-level blocks fade and slide in as they enter the viewport.
  var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  var items = Array.prototype.slice.call(content.children).filter(function (el) {
    return !(el.matches && (el.matches('p:first-child') || el.matches('p:nth-child(2)')));
  });
  items.forEach(function (el, i) {
    el.classList.add('reveal');
    el.style.setProperty('--reveal-delay', (i % 3) * 70 + 'ms');
  });
  if (reduce || !('IntersectionObserver' in window)) {
    items.forEach(function (el) { el.classList.add('in'); });
  } else {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('in');
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.01, rootMargin: '0px 0px -6% 0px' });
    items.forEach(function (el) { io.observe(el); });
  }

  // Top reading-progress bar.
  var progress = document.getElementById('progress');
  var ticking = false;
  function updateProgress() {
    var max = document.documentElement.scrollHeight - window.innerHeight;
    var p = max > 0 ? Math.min(1, Math.max(0, window.scrollY / max)) : 0;
    progress.style.transform = 'scaleX(' + p.toFixed(4) + ')';
    ticking = false;
  }
  function onScroll() {
    if (!ticking) { ticking = true; window.requestAnimationFrame(updateProgress); }
  }
  window.addEventListener('scroll', onScroll, { passive: true });
  window.addEventListener('resize', onScroll);
  updateProgress();
})();
</script>
</body>
</html>
"""


def main() -> None:
    with open(README, encoding="utf-8") as fh:
        markdown = fh.read()
    with open(MARKED, encoding="utf-8") as fh:
        marked = fh.read()

    print("Embedding assets:")
    assets = collect_assets(markdown)

    readme_js = json.dumps(markdown, ensure_ascii=False).replace("</", "<\\/")
    assets_js = json.dumps(assets, ensure_ascii=True).replace("</", "<\\/")

    html = (
        SHELL.replace("__CSS__", CSS)
        .replace("__COUNT__", str(len(assets)))
        .replace("__README__", readme_js)
        .replace("__ASSETS__", assets_js)
        .replace("__MARKED__", marked)
    )
    with open(OUT, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(html)
    print(f"Wrote {OUT} ({os.path.getsize(OUT):,} bytes, {len(assets)} embedded assets)")


if __name__ == "__main__":
    main()
