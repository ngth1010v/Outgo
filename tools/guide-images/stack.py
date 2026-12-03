import sys
from PIL import Image
out, lang, names = sys.argv[1], sys.argv[2], sys.argv[3:]
ims = [Image.open(f"{lang}_{n}.png") for n in names]
W = Image.new("RGB", (max(i.width for i in ims), 582 * len(ims)), "white")
for k, i in enumerate(ims):
    W.paste(i, (0, 582 * k))
W.save(out)
