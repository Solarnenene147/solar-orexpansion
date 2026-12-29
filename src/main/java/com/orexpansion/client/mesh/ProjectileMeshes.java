package com.orexpansion.client.mesh;

import com.orexpansion.client.mesh.Mesh.Layer;

/** Hình pixel 3D của từng loại đạn, dựng một lần rồi dùng lại. */
public final class ProjectileMeshes {

    private static final Layer S = Layer.SOLID, B = Layer.BRIGHT, C = Layer.CLEAR;

    public static final Mesh ICE_ARROW = iceArrow();
    public static final Mesh ICE_CLUSTER = iceCluster();
    public static final Mesh FATE_BULLET = fateBullet();
    public static final Mesh DEMON_SEED = demonSeed();
    public static final Mesh LIGHT_SHOT = lightShot();
    public static final Mesh DREAD_BOLT = dreadBolt(0xFF8C949E, 0xFFC4202F);
    public static final Mesh DREAD_BOLT_FLAME = dreadBolt(0xFF6E5B55, 0xFFFF8A1E);
    public static final Mesh MAGMA_BULLET = magmaBullet();
    public static final Mesh LAVA_BOMB = lavaBomb();

    private static Mesh iceArrow() {
        Voxels v = new Voxels();
        for (int z = -12; z <= 4; z++) v.set(0, 0, z, 0xFF5E93E8, S);
        // Đầu mũi: tinh thể bậc thang
        v.slice(5, 1, 1, 0xFF74A8FC, S);
        for (int z = 6; z <= 8; z++) v.slice(z, 2, 2, 0xFF9CC4FF, B);
        for (int z = 9; z <= 11; z++) v.slice(z, 1, 1, 0xFFCBE2FF, B);
        v.set(0, 0, 12, 0xFFF2F9FF, B);
        v.set(0, 0, 13, 0xFFFFFFFF, B);
        // Gai băng lỉa chỉa, chĩa ra ngoài và ngược về sau
        for (int k = 1; k <= 5; k++) {
            int color = k >= 4 ? 0xFFF2F9FF : 0xFFAFD0FF;
            v.four(k, 0, 7 - k, color, B);
            if (k < 4) v.four(k, 0, 6 - k, 0xFF86B4FA, S);
        }
        for (int k = 1; k <= 3; k++) {
            v.four(k, k, 1 - k, k == 3 ? 0xFFE4F1FF : 0xFF86B4FA, B);
            v.four(k, k, -k, 0xFF74A8FC, S);
        }
        // Đuôi
        for (int k = 1; k <= 3; k++) {
            v.four(k, 0, -9 - k, 0xFFAFD0FF, S);
            v.four(k, 0, -8 - k, 0xFF74A8FC, S);
        }
        return v.build(0);
    }

    /** Cụm băng nhọn mọc quanh khối 1x1x1, gốc ở tâm đáy (Y là chiều cao). */
    private static Mesh iceCluster() {
        Voxels v = new Voxels();
        int[][] shards = { // x, z, hướng ngả x, hướng ngả z, chiều cao
                {8, 0, 1, 0, 9}, {-8, 2, -1, 0, 7}, {1, 8, 0, 1, 6}, {-2, -8, 0, -1, 10},
                {7, 7, 1, 1, 5}, {-7, -6, -1, -1, 4}, {-7, 7, -1, 1, 8}, {7, -7, 1, -1, 6}};
        for (int[] s : shards) {
            for (int y = 0; y < s[4]; y++) {
                int lean = y * 3 / s[4];
                int x = s[0] + s[2] * lean, z = s[1] + s[3] * lean;
                int color = y > s[4] * 2 / 3 ? 0xF0EAF5FF : 0xD891B6FD;
                v.set(x, y, z, color, C);
                if (y < s[4] / 2) { // gốc dày hơn
                    v.set(x - s[2], y, z, color, C);
                    v.set(x, y, z - s[3], color, C);
                }
            }
        }
        // Chóp băng trên đỉnh
        int[][] crowns = {{-4, -3, 5}, {3, 2, 4}, {-1, 4, 3}, {4, -4, 3}};
        for (int[] c : crowns) {
            for (int y = 0; y < c[2]; y++) v.set(c[0], 16 + y, c[1], y == c[2] - 1 ? 0xF0FFFFFF : 0xD8AFD0FF, C);
        }
        return v.build(0.5F);
    }

    private static Mesh fateBullet() {
        Voxels v = new Voxels();
        v.slice(-3, 1, 2, 0xFF8A5A22, S);
        for (int z = -2; z <= 2; z++) v.slice(z, 1, 2, z == 0 ? 0xFF4BE0CC : 0xFFE7B04A, z == 0 ? B : S);
        v.slice(3, 1, 1, 0xFFF4CF6E, S);
        v.set(0, 0, 4, 0xFFFFF0B0, B);
        return v.build(0);
    }

    private static Mesh demonSeed() {
        Voxels v = new Voxels();
        for (int z = -2; z <= 2; z++) {
            int r = 3 - Math.abs(z);
            v.slice(z, 2, Math.max(1, r + (z == 0 ? 0 : 1)), z == 0 ? 0xFF8CF032 : 0xFF6B3A24, z == 0 ? B : S);
        }
        v.set(0, 0, 3, 0xFF4A2416, S);
        v.four(3, 0, -1, 0xFF9BFF3C, B);
        // Rễ đuôi
        for (int k = 1; k <= 3; k++) {
            v.set(0, 0, -2 - k, 0xFF3C8A28, S);
            v.four(k, 0, -2 - k, k == 3 ? 0xFF9BE85A : 0xFF4FA832, S);
        }
        return v.build(0);
    }

    private static Mesh lightShot() {
        Voxels v = new Voxels();
        for (int z = -1; z <= 1; z++) v.slice(z, 1, 2, 0xFFFFFFFF, B);
        for (int k = 2; k <= 4; k++) {
            int color = k == 4 ? 0xFF4FD6FF : 0xFFB4F1FF;
            v.four(k, 0, 0, color, B);
            v.set(0, 0, k, color, B);
            v.set(0, 0, -k, color, B);
        }
        v.four(2, 2, 0, 0xFF7FE4FF, B);
        return v.build(0);
    }

    private static Mesh dreadBolt(int steel, int core) {
        Voxels v = new Voxels();
        for (int z = -4; z <= 1; z++) v.set(0, 0, z, Mesh.shade(steel, 0.65F), S);
        v.slice(0, 1, 1, core, B);
        v.slice(2, 2, 2, Mesh.shade(steel, 0.8F), S);
        v.slice(3, 1, 2, steel, S);
        v.slice(4, 1, 1, steel, S);
        v.set(0, 0, 5, Mesh.shade(steel, 1.25F), S);
        for (int k = 1; k <= 2; k++) {
            v.four(k, 0, -2 - k, core, B);
            v.four(k, 0, -3 - k, Mesh.shade(core, 0.7F), S);
        }
        return v.build(0);
    }

    private static Mesh magmaBullet() {
        Voxels v = new Voxels();
        v.slice(-4, 1, 1, 0xFF2E1B18, S);
        for (int z = -3; z <= 2; z++) {
            boolean hot = z == -1 || z == 2;
            v.slice(z, 1, 2, hot ? 0xFFFF7A14 : 0xFF4A2A22, hot ? B : S);
        }
        v.slice(3, 1, 1, 0xFFFFA02A, B);
        v.set(0, 0, 4, 0xFFFFDC5A, B);
        return v.build(0);
    }

    /** Cục magma như khối magma thu nhỏ: vỏ đá có vân dung nham. */
    private static Mesh lavaBomb() {
        Voxels v = new Voxels();
        for (int x = -3; x <= 3; x++) {
            for (int y = -3; y <= 3; y++) {
                for (int z = -3; z <= 3; z++) {
                    int edges = (Math.abs(x) == 3 ? 1 : 0) + (Math.abs(y) == 3 ? 1 : 0) + (Math.abs(z) == 3 ? 1 : 0);
                    if (edges > 1) continue; // gọt cạnh cho bớt vuông
                    int n = Math.floorMod(x * 31 + y * 17 + z * 13 + x * y * z, 7);
                    if (n < 2) v.set(x, y, z, n == 0 ? 0xFFFFC23A : 0xFFFF7010, B);
                    else v.set(x, y, z, n < 4 ? 0xFF5A2A1E : 0xFF3A1D18, S);
                }
            }
        }
        return v.build(0);
    }

    private ProjectileMeshes() {}
}
