package com.orexpansion.item.weapon.astralitecompass;

import com.orexpansion.client.mesh.Mesh;
import org.joml.Vector3f;

/** Dựng các mảnh "chòm sao": sao, đường nối, mặt trong suốt. */
final class StarMesh {

    /** Đường nối: hai dải vuông góc nhau nên nhìn từ hướng nào cũng thấy. */
    static void line(Mesh m, Vector3f a, Vector3f b, float width, int argb) {
        Vector3f d = new Vector3f(b).sub(a);
        if (d.lengthSquared() < 1.0E-8F) return;
        Vector3f s = new Vector3f(d).cross(Math.abs(d.z) < Math.abs(d.y) ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0))
                .normalize().mul(width / 2);
        Vector3f t = new Vector3f(d).cross(s).normalize().mul(width / 2);
        for (Vector3f side : new Vector3f[] {s, t}) {
            quad(m, new Vector3f(a).add(side), new Vector3f(b).add(side),
                    new Vector3f(b).sub(side), new Vector3f(a).sub(side), argb, Mesh.Layer.BRIGHT);
        }
    }

    /** Ngôi sao hình bát diện. */
    static void star(Mesh m, Vector3f c, float size, int argb) {
        Vector3f[] x = {new Vector3f(c).add(size, 0, 0), new Vector3f(c).add(0, 0, size),
                new Vector3f(c).add(-size, 0, 0), new Vector3f(c).add(0, 0, -size)};
        Vector3f top = new Vector3f(c).add(0, size, 0);
        Vector3f bottom = new Vector3f(c).add(0, -size, 0);
        for (int i = 0; i < 4; i++) {
            Vector3f a = x[i], b = x[(i + 1) % 4];
            quad(m, top, a, b, b, argb, Mesh.Layer.BRIGHT);
            quad(m, bottom, b, a, a, argb, Mesh.Layer.BRIGHT);
        }
    }

    /** Mặt đa giác trong mờ. */
    static void panel(Mesh m, Vector3f[] p, int argb) {
        for (int i = 1; i + 1 < p.length; i++) {
            quad(m, p[0], p[i], p[i + 1], p[i + 1], argb, Mesh.Layer.CLEAR);
        }
    }

    static void quad(Mesh m, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int argb, Mesh.Layer layer) {
        // bỏ mặt suy biến để pháp tuyến không thành NaN
        if (new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b)).lengthSquared() < 1.0E-14F) return;
        m.quad(new float[] {a.x, a.y, a.z}, new float[] {b.x, b.y, b.z},
                new float[] {c.x, c.y, c.z}, new float[] {d.x, d.y, d.z}, argb, layer);
    }

    static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) ((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        }
        return out;
    }

    private StarMesh() {}
}
