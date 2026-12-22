"""Verify generated icon file sizes."""
import os

def list_icon_sizes(name, path):
    print(f"{name}:")
    for f in sorted(os.listdir(path)):
        if f.endswith(('.png', '.ico')):
            full_path = os.path.join(path, f)
            size = os.path.getsize(full_path)
            print(f"  {f}: {size} bytes")

# Tauri icons
list_icon_sizes("Tauri icons", r'examples\desktop\src-tauri\icons')

# Web icons
list_icon_sizes("Web icons", r'examples\web\public')

# Android mipmap icons
android_res = r'examples\android\app\src\main\res'
densities = ['mipmap-mdpi', 'mipmap-hdpi', 'mipmap-xhdpi', 'mipmap-xxhdpi', 'mipmap-xxxhdpi']
for density in densities:
    path = os.path.join(android_res, density)
    if os.path.exists(path):
        list_icon_sizes(f"Android {density}", path)
