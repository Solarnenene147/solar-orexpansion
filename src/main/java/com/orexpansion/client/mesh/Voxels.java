package com.orexpansion.client.mesh;

import com.orexpansion.client.mesh.Mesh.Layer;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ghép các khối 1 pixel (1/16 block) kiểu Minecraft, chỉ giữ mặt lộ ra ngoài. */
final class Voxels {

    private record Pos(int x, int y, int z) {}

    private record Pixel(int argb, Layer layer) {}

    private final Map<Pos, Pixel> pixels = new LinkedHashMap<>();

    void set(int x, int y, int z, int argb, Layer layer) {
        pixels.put(new Pos(x, y, z), new Pixel(argb, layer));
    }

    /** Đặt cùng một pixel ở 4 phía quanh trục Z (phải, trên, trái, dưới). */
    void four(int out, int side, int z, int argb, Layer layer) {
        set(out, side, z, argb, layer);
        set(-side, out, z, argb, layer);
        set(-out, -side, z, argb, layer);
        set(side, -out, z, argb, layer);
    }

    /** Lát cắt hình thoi |x| + |y| <= r, giới hạn mỗi chiều bởi half. */
    void slice(int z, int half, int r, int argb, Layer layer) {
        for (int x = -half; x <= half; x++) {
            for (int y = -half; y <= half; y++) {
                if (Math.abs(x) + Math.abs(y) <= r) set(x, y, z, argb, layer);
            }
        }
    }

    /** y0: dịch theo trục Y (đơn vị pixel). Mỗi pixel lệch sáng tối nhẹ như texture vanilla. */
    Mesh build(float y0) {
        Mesh mesh = new Mesh();
        pixels.forEach((p, px) -> {
            int noise = Math.floorMod(p.x * 734287 ^ p.y * 912271 ^ p.z * 438289, 5);
            int color = Mesh.shade(px.argb, 0.88F + noise * 0.06F);
            for (int axis = 0; axis < 3; axis++) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    Pos next = new Pos(p.x + (axis == 0 ? sign : 0), p.y + (axis == 1 ? sign : 0),
                            p.z + (axis == 2 ? sign : 0));
                    Pixel other = pixels.get(next);
                    // Mặt bị che thì bỏ; pixel trong mờ không che pixel đặc
                    if (other != null && (other.layer != Layer.CLEAR || px.layer == Layer.CLEAR)) continue;
                    face(mesh, p, y0, axis, sign, color, px.layer);
                }
            }
        });
        return mesh;
    }

    private static void face(Mesh mesh, Pos p, float y0, int axis, int sign, int color, Layer layer) {
        int u = (axis + 1) % 3, v = (axis + 2) % 3;
        float[][] quad = new float[4][];
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        for (int i = 0; i < 4; i++) {
            int[] c = corners[sign > 0 ? i : 3 - i];
            float[] at = {p.x, p.y + y0, p.z};
            at[axis] += sign * 0.5F;
            at[u] += c[0] * 0.5F;
            at[v] += c[1] * 0.5F;
            quad[i] = new float[]{at[0] / 16, at[1] / 16, at[2] / 16};
        }
        mesh.quad(quad[0], quad[1], quad[2], quad[3], color, layer);
    }
}
