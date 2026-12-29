package com.orexpansion.client.mesh;

import java.util.ArrayList;
import java.util.List;

/** Lưới 3D dựng từ các pixel khối, Java thuần. Trục +Z là hướng bay, đơn vị là block. */
public final class Mesh {

    /** SOLID: đặc, nhận ánh sáng. BRIGHT: đặc, tự sáng. CLEAR: trong mờ. */
    public enum Layer { SOLID, BRIGHT, CLEAR }

    /** Bốn đỉnh, pháp tuyến và màu ARGB. */
    public record Face(float[] v, float[] n, int argb, Layer layer) {}

    public final List<Face> faces = new ArrayList<>();

    public void quad(float[] a, float[] b, float[] c, float[] d, int argb, Layer layer) {
        float ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        float vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        faces.add(new Face(new float[]{a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], d[0], d[1], d[2]},
                new float[]{nx / len, ny / len, nz / len}, argb, layer));
    }

    public static int shade(int argb, float f) {
        int r = Math.min(255, (int) ((argb >> 16 & 255) * f));
        int g = Math.min(255, (int) ((argb >> 8 & 255) * f));
        int b = Math.min(255, (int) ((argb & 255) * f));
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }
}
