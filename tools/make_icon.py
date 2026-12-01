"""生成 Islet 模组图标：128x128 等轴草方块（严格 2:1）+ 悬浮岛标胶囊 + 阴影 + 1px 描边。"""
from PIL import Image, ImageDraw
import random

S = 128
img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

cx, cy = 64, 62
hw, hh = 44, 22
side = 24

top_pt = (cx, cy - hh)
right_pt = (cx + hw, cy)
bottom_pt = (cx, cy + hh)
left_pt = (cx - hw, cy)

left_bot = (left_pt[0], left_pt[1] + side)
bottom_bot = (bottom_pt[0], bottom_pt[1] + side)
right_bot = (right_pt[0], right_pt[1] + side)

# 悬浮阴影（贴地、扁）
d.ellipse([cx - 38, bottom_bot[1] + 8, cx + 38, bottom_bot[1] + 22], fill=(18, 13, 24, 100))

# 左右侧面（泥土）
d.polygon([left_pt, bottom_pt, bottom_bot, left_bot], fill=(0x8A, 0x69, 0x45, 255))
d.polygon([bottom_pt, right_pt, right_bot, bottom_bot], fill=(0x63, 0x47, 0x2C, 255))

# 草裙 4px
d.polygon([left_pt, bottom_pt,
           (bottom_pt[0], bottom_pt[1] + 4), (left_pt[0], left_pt[1] + 4)],
          fill=(0x6B, 0xA0, 0x33, 255))
d.polygon([bottom_pt, right_pt,
           (right_pt[0], right_pt[1] + 4), (bottom_pt[0], bottom_pt[1] + 4)],
          fill=(0x50, 0x7D, 0x25, 255))

# 顶面
d.polygon([top_pt, right_pt, bottom_pt, left_pt], fill=(0x7D, 0xB4, 0x43, 255))

# 顶面纹理
random.seed(5)
lighter = (0x8F, 0xC5, 0x52, 255)
darker = (0x6C, 0x9E, 0x37, 255)
placed = 0
while placed < 22:
    px = random.randint(left_pt[0] + 6, right_pt[0] - 6)
    py = random.randint(top_pt[1] + 5, bottom_pt[1] - 5)
    if abs(px - cx) / hw + abs(py - cy) / hh > 0.9:
        continue
    d.point((px, py), fill=lighter if placed % 2 == 0 else darker)
    placed += 1

random.seed(3)
for _ in range(10):
    px = random.randint(left_pt[0] + 3, bottom_pt[0] - 3)
    py = random.randint(left_pt[1] + 7, left_bot[1] - 2)
    d.point((px, py), fill=(0x7A, 0x5A, 0x39, 255))

# 顶面高光
d.line([top_pt, left_pt], fill=(0xA6, 0xDD, 0x6A, 255), width=1)
d.line([top_pt, right_pt], fill=(0x8D, 0xC5, 0x54, 255), width=1)

# 外轮廓
outline = [top_pt, right_pt, right_bot, bottom_bot, left_bot, left_pt]
d.line(outline + [outline[0]], fill=(0x1B, 0x16, 0x1F, 255), width=1)
d.line([top_pt, right_pt, bottom_pt, left_pt, top_pt], fill=(0x1B, 0x16, 0x1F, 255), width=1)

# 悬浮岛标：深紫胶囊 + 左侧绿色强调条（Islet 自身的视觉符号）
cap_x, cap_y, cap_w, cap_h = 36, 6, 56, 17
d.rounded_rectangle([cap_x, cap_y, cap_x + cap_w, cap_y + cap_h], radius=8,
                    fill=(0x1B, 0x16, 0x1F, 255))
d.rounded_rectangle([cap_x + 1, cap_y + 1, cap_x + cap_w - 1, cap_y + cap_h - 1], radius=7,
                    fill=(0x33, 0x2B, 0x42, 255))
d.rounded_rectangle([cap_x + 4, cap_y + 4, cap_x + 7, cap_y + cap_h - 4], radius=2,
                    fill=(0x57, 0xC7, 0x85, 255))
# 胶囊内的文字行（两条浅色短横，模拟标题 + 副标题）
d.line([cap_x + 12, cap_y + 6, cap_x + 38, cap_y + 6], fill=(0xE6, 0xE1, 0xEA, 255), width=2)
d.line([cap_x + 12, cap_y + 11, cap_x + 30, cap_y + 11], fill=(0x8A, 0x82, 0x94, 255), width=1)

img.save("src/main/resources/assets/islet/icon.png")
print("saved", img.size)
