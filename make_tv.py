# Puts YOUR OWN (or permitted) video on the TV.  Needs ffmpeg + Pillow.
# Usage: python make_tv.py myvideo.mp4
import subprocess, sys, tempfile, glob
from PIL import Image
d = tempfile.mkdtemp()
subprocess.run(['ffmpeg', '-i', sys.argv[1], '-vf', 'fps=2.5,scale=128:64', '-frames:v', '24', d + '/%02d.png'], check=True)
frames = sorted(glob.glob(d + '/*.png'))
strip = Image.new('RGBA', (128 * 24, 64))
for i in range(24):
    strip.paste(Image.open(frames[i % len(frames)]), (i * 128, 0))
strip.save('src/main/resources/assets/horror/textures/font/tv.png')
print('TV updated. Upload tv.png and rebuild.')
