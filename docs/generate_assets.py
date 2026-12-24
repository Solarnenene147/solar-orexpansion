#!/usr/bin/env python3
"""
Regenerates the SVG images used by README.md (banner, divider, progress bars).

How to update progress:
  1. Edit the numbers in PROGRESS below.
  2. Run:  python docs/generate_assets.py
  3. Commit the changed files in docs/assets/.
"""
from pathlib import Path

# key: (label, done, total)
PROGRESS = {
    "ores":    ("Ores",     36, 36),
    "weapons": ("Weapons",   14, 36),
    "armor":   ("Armor",     0, 36),
}

OUT = Path(__file__).parent / "assets"
OUT.mkdir(parents=True, exist_ok=True)
FONT = "'Segoe UI', 'Helvetica Neue', Arial, sans-serif"

COLORS = {
    "ores":    ("#f59e0b", "#fde047"),
    "weapons": ("#ef4444", "#fb923c"),
    "armor":   ("#38bdf8", "#818cf8"),
    "overall": ("#a78bfa", "#f472b6"),
}
MATERIALS = ["#d97b45", "#d8d8d8", "#e11d1d", "#2f5fd0", "#22c55e",
             "#facc15", "#b07ae0", "#4aedd9", "#5b4a52"]  # copper..netherite

X0, X1 = 24, 696
W_TRACK = X1 - X0


def progress_svg(key, label, done, total, segmented=True):
    c1, c2 = COLORS[key]
    pct = round(100 * done / total) if total else 0
    complete = done >= total
    status = "COMPLETE" if complete else f"{pct}%"
    status_color = "#4ade80" if complete else "#94a3b8"

    cells = []
    if segmented:
        gap = 3
        cw = (W_TRACK - gap * (total - 1)) / total
        for i in range(total):
            x = X0 + i * (cw + gap)
            fill = "url(#g)" if i < done else "#1e293b"
            cells.append(f'<rect x="{x:.2f}" y="38" width="{cw:.2f}" height="14" rx="3" fill="{fill}"/>')
    else:
        cells.append(f'<rect x="{X0}" y="38" width="{W_TRACK}" height="14" rx="7" fill="#1e293b"/>')
        if done:
            fw = max(14, W_TRACK * done / total)
            cells.append(f'<rect x="{X0}" y="38" width="{fw:.2f}" height="14" rx="7" fill="url(#g)"/>')

    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="720" height="64" viewBox="0 0 720 64" role="img" aria-label="{label}: {done} of {total}">
  <defs>
    <linearGradient id="g" gradientUnits="userSpaceOnUse" x1="{X0}" y1="0" x2="{X1}" y2="0">
      <stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/>
    </linearGradient>
  </defs>
  <rect width="720" height="64" rx="14" fill="#0f172a"/>
  <rect x="0.5" y="0.5" width="719" height="63" rx="13.5" fill="none" stroke="#334155"/>
  <text x="{X0}" y="26" fill="#f1f5f9" font-family="{FONT}" font-size="16" font-weight="700">{label}</text>
  <text x="{X1}" y="26" fill="{c2}" font-family="{FONT}" font-size="16" font-weight="700" text-anchor="end">{done} / {total}</text>
  <text x="{X1 - 78}" y="26" fill="{status_color}" font-family="{FONT}" font-size="12" font-weight="700" letter-spacing="2" text-anchor="end">{status}</text>
  {chr(10).join("  " + c for c in cells).strip()}
</svg>
'''


def banner_svg():
    gems = []
    start = 640 - 4 * 60
    for i, c in enumerate(MATERIALS):
        cx, cy = start + i * 60, 262
        gems.append(f'<polygon points="{cx},{cy-17} {cx+17},{cy} {cx},{cy+17} {cx-17},{cy}" fill="{c}" stroke="#ffffff" stroke-opacity="0.35" stroke-width="1.5"/>')
        gems.append(f'<polygon points="{cx},{cy-17} {cx+17},{cy} {cx},{cy}" fill="#ffffff" fill-opacity="0.18"/>')
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1280" height="340" viewBox="0 0 1280 340" role="img" aria-label="OrExpansion">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0" stop-color="#0b1020"/><stop offset="0.5" stop-color="#1a1440"/><stop offset="1" stop-color="#0b1020"/>
    </linearGradient>
    <linearGradient id="title" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="#e8834a"/><stop offset="0.5" stop-color="#fde047"/><stop offset="1" stop-color="#4aedd9"/>
    </linearGradient>
    <radialGradient id="glow1" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#e8834a" stop-opacity="0.35"/><stop offset="1" stop-color="#e8834a" stop-opacity="0"/>
    </radialGradient>
    <radialGradient id="glow2" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#4aedd9" stop-opacity="0.28"/><stop offset="1" stop-color="#4aedd9" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <rect width="1280" height="340" rx="24" fill="url(#bg)"/>
  <circle cx="220" cy="60" r="300" fill="url(#glow1)"/>
  <circle cx="1070" cy="320" r="320" fill="url(#glow2)"/>
  <rect x="1" y="1" width="1278" height="338" rx="23" fill="none" stroke="#ffffff" stroke-opacity="0.12" stroke-width="2"/>
  <text x="640" y="140" text-anchor="middle" font-family="{FONT}" font-size="104" font-weight="800" letter-spacing="2" fill="url(#title)">OrExpansion</text>
  <text x="640" y="196" text-anchor="middle" font-family="{FONT}" font-size="28" fill="#cbd5e1">Fuse materials. Forge alloys. Expand your progression.</text>
  {chr(10).join("  " + g for g in gems).strip()}
  <text x="640" y="318" text-anchor="middle" font-family="{FONT}" font-size="14" font-weight="600" letter-spacing="5" fill="#94a3b8">MINECRAFT 1.20.1  •  FORGE 47.x  •  JAVA 17</text>
</svg>
'''


def divider_svg():
    stops = []
    n = len(MATERIALS)
    for i, c in enumerate(MATERIALS):
        stops.append(f'<stop offset="{(i + 0.5) / n:.3f}" stop-color="{c}"/>')
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="1200" height="6" viewBox="0 0 1200 6" preserveAspectRatio="none">
  <defs>
    <linearGradient id="d" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0" stop-color="{MATERIALS[0]}" stop-opacity="0"/>
      {chr(10).join("      " + s for s in stops).strip()}
      <stop offset="1" stop-color="{MATERIALS[-1]}" stop-opacity="0"/>
    </linearGradient>
  </defs>
  <rect width="1200" height="6" rx="3" fill="url(#d)"/>
</svg>
'''


def main():
    total_done = total_all = 0
    for key, (label, done, total) in PROGRESS.items():
        (OUT / f"progress-{key}.svg").write_text(progress_svg(key, label, done, total), encoding="utf-8")
        total_done += done
        total_all += total
    (OUT / "progress-overall.svg").write_text(
        progress_svg("overall", "Overall Progress", total_done, total_all, segmented=False), encoding="utf-8")
    (OUT / "banner.svg").write_text(banner_svg(), encoding="utf-8")
    (OUT / "divider.svg").write_text(divider_svg(), encoding="utf-8")
    print(f"Done. Overall {total_done}/{total_all} ({round(100 * total_done / total_all)}%)")


if __name__ == "__main__":
    main()
