// 把 TACZ 的 Bedrock 几何 (assets/tacz/models/bedrock/gun_smith_table.json)
// 转成 Java block model：镜像 X 轴、单轴旋转透传、多轴旋转烘成 AABB、统一缩放到 1 格。
// 用法: node tools/convert-bedrock-model.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..');
const SRC = path.join(ROOT, 'tools', 'gun_smith_table.json');
const OUT_MODEL = path.join(ROOT, 'src', 'main', 'resources', 'assets', 'tacz_gun_level', 'models', 'block', 'gun_upgrade_table.json');
const OUT_TEX = path.join(ROOT, 'src', 'main', 'resources', 'assets', 'tacz_gun_level', 'textures', 'block', 'gun_smith_table.png');

const geo = JSON.parse(fs.readFileSync(SRC, 'utf8').replace(/^/, ''))['minecraft:geometry'][0];
const texW = geo.description.texture_width;
const uvScale = 16 / texW; // 128px 图集 -> 16 模型单位

const add = (a, b) => [a[0] + b[0], a[1] + b[1], a[2] + b[2]];
const rot = (v, axis, deg) => {
  const r = deg * Math.PI / 180, c = Math.cos(r), s = Math.sin(r);
  if (axis === 0) return [v[0], c * v[1] - s * v[2], s * v[1] + c * v[2]];
  if (axis === 1) return [c * v[0] + s * v[2], v[1], -s * v[0] + c * v[2]];
  return [c * v[0] - s * v[1], s * v[0] + c * v[1], v[2]];
};

function cubeCorners(origin, size) {
  const [x, y, z] = origin, [sx, sy, sz] = size, out = [];
  for (const dx of [0, sx]) for (const dy of [0, sy]) for (const dz of [0, sz]) out.push([x + dx, y + dy, z + dz]);
  return out;
}

const raw = [];
for (const bone of geo.bones) {
  for (const c of bone.cubes || []) {
    let corners = cubeCorners(c.origin, c.size);
    const pivot = c.pivot || bone.pivot || [0, 0, 0];
    const rotv = c.rotation || [0, 0, 0];
    const axes = rotv.map((v, i) => [v, i]).filter(([v]) => Math.abs(v) > 1e-6);
    let single = null;
    if (axes.length === 1) {
      single = { axis: ['x', 'y', 'z'][axes[0][1]], angle: axes[0][0] };
    } else {
      for (let i = 2; i >= 0; i--) { // 多轴：按 ZYX 依次烘进 AABB
        if (Math.abs(rotv[i]) > 1e-6) {
          corners = corners.map(v => add(rot(v.map((p, k) => p - pivot[k]), i, rotv[i]), pivot));
        }
      }
    }
    raw.push({ corners, uv: c.uv, single, pivot });
  }
}

// 镜像 X：Bedrock 几何与 Java 模型的 X 轴相反
for (const e of raw) {
  e.corners = e.corners.map(v => [-v[0], v[1], v[2]]);
  e.pivot = [-e.pivot[0], e.pivot[1], e.pivot[2]];
  if (e.single) e.single.angle = -e.single.angle;
  const t = e.uv.east; e.uv.east = e.uv.west; e.uv.west = t;
}

let min = [1e9, 1e9, 1e9], max = [-1e9, -1e9, -1e9];
for (const e of raw) for (const v of e.corners) for (let i = 0; i < 3; i++) {
  min[i] = Math.min(min[i], v[i]);
  max[i] = Math.max(max[i], v[i]);
}
const span = max.map((m, i) => m - min[i]);
const scale = 16 / Math.max(...span);
const off = [(16 - span[0] * scale) / 2 - min[0] * scale, -min[1] * scale, (16 - span[2] * scale) / 2 - min[2] * scale];
const r4 = v => Math.round(v * 10000) / 10000;
const map = v => [r4(v[0] * scale + off[0]), r4(v[1] * scale + off[1]), r4(v[2] * scale + off[2])];

const DIRS = { north: [0, 0, -1], south: [0, 0, 1], east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };
const elements = [];
let bbox = [1e9, 1e9, 1e9, -1e9, -1e9, -1e9];
for (const e of raw) {
  const pts = e.corners.map(map);
  const from = [0, 1, 2].map(i => r4(Math.min(...pts.map(p => p[i]))));
  const to = [0, 1, 2].map(i => r4(Math.max(...pts.map(p => p[i]))));
  if (to[0] - from[0] < 1e-4 || to[1] - from[1] < 1e-4 || to[2] - from[2] < 1e-4) continue;
  const faces = {};
  for (const [name, d] of Object.entries(DIRS)) {
    const u = e.uv[name];
    if (!u) continue;
    let x1, y1, w, h;
    if (Array.isArray(u)) {
      const rect = u;
      [x1, y1] = rect;
      w = rect[2] - x1;
      h = rect[3] - y1;
    } else {
      [x1, y1] = u.uv;
      [w, h] = u.uv_size || [0, 0];
    }
    if (w === 0 || h === 0) continue; // 零面积面（bedrock 里常见于薄片）不输出
    faces[name] = {
      uv: [r4(x1 * uvScale), r4(y1 * uvScale), r4((x1 + w) * uvScale), r4((y1 + h) * uvScale)],
      texture: '#atlas',
    };
  }
  if (!Object.keys(faces).length) continue;
  const el = { from, to, faces };
  if (e.single) {
    el.rotation = { origin: map(e.pivot), axis: e.single.axis, angle: r4(e.single.angle), rescale: false };
  }
  elements.push(el);
  for (let i = 0; i < 3; i++) {
    bbox[i] = Math.min(bbox[i], from[i]);
    bbox[3 + i] = Math.max(bbox[3 + i], to[i]);
  }
}

const model = {
  credit: 'converted from TACZ assets/tacz/models/bedrock/gun_smith_table.json (geometry.GunSmith_bench)',
  parent: 'block/block',
  textures: { atlas: 'tacz_gun_level:block/gun_smith_table', particle: 'tacz_gun_level:block/gun_smith_table' },
  elements,
};
fs.mkdirSync(path.dirname(OUT_MODEL), { recursive: true });
fs.writeFileSync(OUT_MODEL, JSON.stringify(model, null, 2));
console.log('elements:', elements.length, 'scale:', r4(scale));
console.log('voxel bbox from/to:', bbox.map(v => r4(v)));
