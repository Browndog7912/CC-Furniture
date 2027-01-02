"""Draws the Light Circuits Connector's item texture."""
import os
from PIL import Image, ImageDraw

img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
d = ImageDraw.Draw(img)
d.rectangle((5, 6, 10, 14), fill=(60, 66, 80, 255), outline=(25, 28, 36, 255))   # handle
d.rectangle((7, 8, 8, 9), fill=(245, 215, 122, 255))                             # lamp on the handle
d.rectangle((6, 11, 9, 12), fill=(120, 130, 145, 255))
for x in (5, 10):                                                                # two copper prongs
    d.line((x, 2, x, 5), fill=(214, 122, 76, 255))
    d.point((x, 1), fill=(255, 190, 140, 255))
d.line((6, 3, 9, 3), fill=(255, 232, 120, 255))                                  # the spark between them
d.point((7, 2), fill=(255, 255, 210, 255)); d.point((8, 4), fill=(255, 255, 210, 255))

root = os.path.join(os.path.dirname(__file__), "..", "common", "src", "main", "resources", "assets", "cc_furniture")
img.save(os.path.join(root, "textures", "item", "light_circuit_connector.png"))
