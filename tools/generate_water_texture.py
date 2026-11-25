"""Generate the seamless contour texture used inside water polygons on the Map tab.

Run from the repository root:

    python tools/generate_water_texture.py

Writes app/src/main/assets/water_texture.png (512 x 512 RGBA).

The scalar field is a sum of sine waves whose wave numbers are integers, so it
is periodic over the tile: the texture tiles without visible seams. The
iso-lines are antialiased and two tones are combined for a soft embossed look.
"""

from pathlib import Path

import numpy as np
from PIL import Image

SIZE = 512
LEVELS = 7
WAVES = 9
SEED = 20261119
LINE_WIDTH_PX = 1.2

DARK_COLOR = (0x7F, 0xC3, 0xE3)
DARK_ALPHA = 0.55
LIGHT_COLOR = (0xFF, 0xFF, 0xFF)
LIGHT_ALPHA = 0.35

OUTPUT = Path(__file__).resolve().parents[1] / "app/src/main/assets/water_texture.png"


def build_phase_field() -> np.ndarray:
    rng = np.random.default_rng(SEED)
    coords = np.arange(SIZE) / SIZE
    xx, yy = np.meshgrid(coords, coords, indexing="xy")

    field = np.zeros((SIZE, SIZE), dtype=np.float64)
    for _ in range(WAVES):
        kx = int(rng.integers(1, 6))
        ky = int(rng.integers(1, 6))
        amplitude = 1.0 / (kx + ky)
        phase = rng.uniform(0.0, 2.0 * np.pi)
        field += amplitude * np.sin(2.0 * np.pi * (kx * xx + ky * yy) + phase)

    field -= field.min()
    field /= field.max()
    return field * LEVELS


def iso_line_alpha(phase: np.ndarray) -> np.ndarray:
    # Central differences respect the wrap-around, keeping the tile seamless.
    grad_x = (np.roll(phase, -1, axis=1) - np.roll(phase, 1, axis=1)) * 0.5
    grad_y = (np.roll(phase, -1, axis=0) - np.roll(phase, 1, axis=0)) * 0.5
    gradient = np.hypot(grad_x, grad_y)

    distance_px = np.abs(phase - np.round(phase)) / np.maximum(gradient, 1e-6)
    half_width = LINE_WIDTH_PX / 2.0
    return np.clip((half_width - distance_px) / half_width, 0.0, 1.0)


def main() -> None:
    phase = build_phase_field()
    line = iso_line_alpha(phase)

    # Shift the white highlight one pixel down-right for a soft emboss.
    light = np.roll(np.roll(line, 1, axis=0), 1, axis=1) * LIGHT_ALPHA
    dark = line * DARK_ALPHA

    alpha = dark + light * (1.0 - dark)
    safe_alpha = np.maximum(alpha, 1e-6)

    rgb = np.zeros((SIZE, SIZE, 3), dtype=np.float64)
    for channel, (dark_value, light_value) in enumerate(zip(DARK_COLOR, LIGHT_COLOR)):
        premultiplied = dark_value * dark + light_value * light * (1.0 - dark)
        rgb[..., channel] = premultiplied / safe_alpha

    rgba = np.zeros((SIZE, SIZE, 4), dtype=np.uint8)
    rgba[..., :3] = np.clip(rgb, 0, 255).astype(np.uint8)
    rgba[..., 3] = np.clip(alpha * 255.0, 0, 255).astype(np.uint8)

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(rgba, "RGBA").save(OUTPUT, optimize=True)
    print(f"wrote {OUTPUT} ({SIZE}x{SIZE}, levels={LEVELS}, waves={WAVES}, seed={SEED})")


if __name__ == "__main__":
    main()
