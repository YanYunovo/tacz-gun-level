# -*- coding: utf-8 -*-
from PIL import Image
im = Image.open(r"..\src\main\resources\assets\tacz_gun_level\textures\item\tactical_chip_thunder_voice.png").convert("RGBA")
crop = im.crop((36, 40, 96, 84))
crop = crop.resize((crop.width * 6, crop.height * 6), Image.NEAREST)
crop.save(r"ui_assets\_screen_zoom_v2.png")
print("saved")
