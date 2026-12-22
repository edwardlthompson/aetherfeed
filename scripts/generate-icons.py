"""Generate all icon assets from Option 3 AetherFeed logo."""

from PIL import Image
import os

# Source image
SOURCE_PATH = r'C:\Users\edwar\.gemini\antigravity\brain\11877a7d-73e0-4926-9f95-79bbf275cee7\aetherfeed-icon-options\option3-aether-astrolabe-full.png'

# Open source image
source_img = Image.open(SOURCE_PATH)
print(f"Source: {source_img.size}, mode: {source_img.mode}")

# Convert to RGBA for transparency support
if source_img.mode != 'RGBA':
    source_img = source_img.convert('RGBA')

# ============================================
# Desktop Tauri icons (examples/desktop/src-tauri/icons/)
# ============================================
TAURI_ICONS_DIR = r'examples\desktop\src-tauri\icons'
os.makedirs(TAURI_ICONS_DIR, exist_ok=True)

# icon.png (512x512 RGBA)
icon_512 = source_img.resize((512, 512), Image.LANCZOS)
icon_512.save(os.path.join(TAURI_ICONS_DIR, 'icon.png'), 'PNG')
print(f"Saved {TAURI_ICONS_DIR}/icon.png (512x512)")

# 32x32.png
icon_32 = source_img.resize((32, 32), Image.LANCZOS)
icon_32.save(os.path.join(TAURI_ICONS_DIR, '32x32.png'), 'PNG')
print(f"Saved {TAURI_ICONS_DIR}/32x32.png (32x32)")

# 128x128.png
icon_128 = source_img.resize((128, 128), Image.LANCZOS)
icon_128.save(os.path.join(TAURI_ICONS_DIR, '128x128.png'), 'PNG')
print(f"Saved {TAURI_ICONS_DIR}/128x128.png (128x128)")

# 128x128@2x.png (256x256)
icon_256 = source_img.resize((256, 256), Image.LANCZOS)
icon_256.save(os.path.join(TAURI_ICONS_DIR, '128x128@2x.png'), 'PNG')
print(f"Saved {TAURI_ICONS_DIR}/128x128@2x.png (256x256)")

# icon.ico (multi-size: 16, 24, 32, 48, 64, 128, 256)
sizes = [16, 24, 32, 48, 64, 128, 256]
ico_images = []
for size in sizes:
    resized = source_img.resize((size, size), Image.LANCZOS)
    ico_images.append(resized)
# Save ICO - use the largest image and pass sizes as a list of tuples (size, mode)
ico_images[-1].save(os.path.join(TAURI_ICONS_DIR, 'icon.ico'), 'ICO')
print(f"Saved {TAURI_ICONS_DIR}/icon.ico (multi-size: {sizes})")

# ============================================
# Android mipmap icons
# ============================================
ANDROID_RES_DIR = r'examples\android\app\src\main\res'

# Define density buckets with sizes
android_densities = {
    'mipmap-mdpi': 48,
    'mipmap-hdpi': 72,
    'mipmap-xhdpi': 96,
    'mipmap-xxhdpi': 144,
    'mipmap-xxxhdpi': 192,
}

for density, size in android_densities.items():
    density_path = os.path.join(ANDROID_RES_DIR, density)
    os.makedirs(density_path, exist_ok=True)
    
    # Resize image
    resized = source_img.resize((size, size), Image.LANCZOS)
    
    # ic_launcher.png (full square)
    resized.save(os.path.join(density_path, 'ic_launcher.png'), 'PNG')
    print(f"Saved {density}/ic_launcher.png ({size}x{size})")
    
    # ic_launcher_round.png (circle crop with transparency)
    from PIL import ImageDraw
    round_img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    # Create circular mask
    mask = Image.new('L', (size, size), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse([0, 0, size, size], fill=255)
    round_img.paste(resized, (0, 0), mask)
    round_img.save(os.path.join(density_path, 'ic_launcher_round.png'), 'PNG')
    print(f"Saved {density}/ic_launcher_round.png ({size}x{size})")

# ============================================
# Web icons (examples/web/public/)
# ============================================
WEB_PUBLIC_DIR = r'examples\web\public'
os.makedirs(WEB_PUBLIC_DIR, exist_ok=True)

# icon-192.png (192x192)
icon_web_192 = source_img.resize((192, 192), Image.LANCZOS)
icon_web_192.save(os.path.join(WEB_PUBLIC_DIR, 'icon-192.png'), 'PNG')
print(f"Saved {WEB_PUBLIC_DIR}/icon-192.png (192x192)")

# icon-512.png (512x512)
icon_web_512 = source_img.resize((512, 512), Image.LANCZOS)
icon_web_512.save(os.path.join(WEB_PUBLIC_DIR, 'icon-512.png'), 'PNG')
print(f"Saved {WEB_PUBLIC_DIR}/icon-512.png (512x512)")

print("\n=== All icon assets generated successfully! ===")
