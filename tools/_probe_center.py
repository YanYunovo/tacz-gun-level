# -*- coding: utf-8 -*-
from PIL import Image
im = Image.open(r"..\src\main\resources\assets\tacz_gun_level\textures\item\tactical_chip_gold.png").convert("RGBA")
crop = im.crop((36, 40, 96, 84))
crop = crop.resize((crop.width * 8, crop.height * 8), Image.NEAREST)
crop.save(r"ui_assets\_screen_zoom.png")
print("saved ui_assets/_screen_zoom.png")
