package com.orexpansion.item.weapon.astralitecompass;

/**
 * 9 chòm sao. duration = số tick chiêu kéo dài (hết mới về dạng la bàn), cooldown = hồi chiêu (giây).
 * stars = toạ độ x,y (ô 0..16, y hướng xuống) để vẽ trên vòng chọn; lines = cặp sao được nối.
 */
public enum Constellation {
    ORION("orion", 0x7FD8FF, 40, 20,
            new int[][] {{3, 1}, {12, 2}, {6, 8}, {8, 7}, {10, 6}, {4, 15}, {13, 13}},
            new int[][] {{0, 2}, {1, 4}, {2, 3}, {3, 4}, {2, 5}, {4, 6}}),
    LEO("leo", 0xFFC53D, 18, 20,
            new int[][] {{13, 1}, {10, 2}, {9, 5}, {11, 8}, {12, 12}, {4, 9}, {0, 13}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 6}, {6, 5}, {5, 3}}),
    DRACO("draco", 0x5CC8FF, 20, 28,
            new int[][] {{2, 2}, {5, 0}, {6, 4}, {3, 6}, {4, 11}, {9, 12}, {11, 7}, {15, 15}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}, {4, 5}, {5, 6}, {6, 7}}),
    HYDRA("hydra", 0xB07BFF, 26, 20,
            new int[][] {{8, 15}, {8, 10}, {4, 7}, {1, 3}, {8, 2}, {12, 6}, {15, 3}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {1, 4}, {1, 5}, {5, 6}}),
    CORVUS("corvus", 0x8C7BFF, 86, 20,
            new int[][] {{3, 2}, {13, 4}, {11, 13}, {4, 11}, {1, 15}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}}),
    VOLANS("volans", 0x6FF0F0, 200, 20,
            new int[][] {{1, 8}, {6, 5}, {8, 10}, {11, 4}, {15, 7}, {12, 12}},
            new int[][] {{0, 1}, {0, 2}, {1, 2}, {1, 3}, {3, 4}, {4, 5}, {5, 2}}),
    PAVO("pavo", 0x35C8C0, 300, 20,
            new int[][] {{8, 15}, {1, 8}, {4, 3}, {8, 1}, {12, 3}, {15, 8}},
            new int[][] {{0, 1}, {0, 2}, {0, 3}, {0, 4}, {0, 5}, {1, 2}, {2, 3}, {3, 4}, {4, 5}}),
    LUPUS("lupus", 0xBFD4FF, 400, 20,
            new int[][] {{1, 2}, {6, 5}, {4, 10}, {9, 8}, {14, 6}, {12, 13}, {15, 14}},
            new int[][] {{0, 1}, {1, 2}, {1, 3}, {3, 4}, {3, 5}, {5, 6}, {2, 3}}),
    CRATER("crater", 0xFFE28A, 240, 20,
            new int[][] {{2, 2}, {5, 8}, {11, 8}, {14, 2}, {8, 11}, {8, 15}, {5, 15}, {11, 15}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {1, 4}, {4, 2}, {4, 5}, {6, 5}, {5, 7}});

    public final String id;
    public final int color;
    public final int duration;
    public final int cooldown;
    public final int[][] stars;
    public final int[][] lines;

    Constellation(String id, int color, int duration, int cooldown, int[][] stars, int[][] lines) {
        this.id = id;
        this.color = color;
        this.duration = duration;
        this.cooldown = cooldown;
        this.stars = stars;
        this.lines = lines;
    }

    public String nameKey() {
        return "constellation.orexpansion." + id;
    }

    public static Constellation byIndex(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
