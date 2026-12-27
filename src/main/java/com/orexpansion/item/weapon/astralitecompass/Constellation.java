package com.orexpansion.item.weapon.astralitecompass;

/**
 * 8 chòm sao. stars = toạ độ x,y (ô 0..16, y hướng xuống) để vẽ trên vòng quay
 * và bằng particle; lines = cặp chỉ số sao được nối với nhau.
 */
public enum Constellation {
    ORION("orion", 0x7FD8FF,
            new int[][] {{3, 1}, {12, 2}, {6, 8}, {8, 7}, {10, 6}, {4, 15}, {13, 13}},
            new int[][] {{0, 2}, {1, 4}, {2, 3}, {3, 4}, {2, 5}, {4, 6}}),
    URSA_MAJOR("ursa_major", 0xD9A066,
            new int[][] {{0, 3}, {4, 5}, {7, 6}, {9, 8}, {9, 12}, {14, 13}, {15, 8}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 3}}),
    LEO("leo", 0xFFD83D,
            new int[][] {{13, 1}, {10, 2}, {9, 5}, {11, 8}, {12, 12}, {4, 9}, {0, 13}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 6}, {6, 5}, {5, 3}}),
    CYGNUS("cygnus", 0xF2F6FF,
            new int[][] {{8, 0}, {8, 6}, {8, 15}, {3, 9}, {0, 13}, {12, 4}, {16, 2}},
            new int[][] {{0, 1}, {1, 2}, {1, 3}, {3, 4}, {1, 5}, {5, 6}}),
    SCORPIUS("scorpius", 0xFF4D5E,
            new int[][] {{13, 0}, {15, 4}, {11, 3}, {9, 6}, {8, 11}, {5, 15}, {1, 13}, {3, 10}},
            new int[][] {{0, 2}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {6, 7}}),
    DRACO("draco", 0xB57BFF,
            new int[][] {{2, 2}, {5, 0}, {6, 4}, {3, 6}, {4, 11}, {9, 12}, {11, 7}, {15, 15}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {3, 4}, {4, 5}, {5, 6}, {6, 7}}),
    AQUARIUS("aquarius", 0x3FA9FF,
            new int[][] {{0, 2}, {4, 5}, {8, 3}, {11, 6}, {15, 4}, {7, 10}, {10, 13}, {6, 16}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {1, 5}, {5, 6}, {6, 7}}),
    ANDROMEDA("andromeda", 0xFF7BD5,
            new int[][] {{0, 13}, {4, 11}, {8, 9}, {15, 3}, {9, 5}, {11, 1}, {12, 12}},
            new int[][] {{0, 1}, {1, 2}, {2, 3}, {2, 4}, {4, 5}, {2, 6}});

    public final String id;
    public final int color;
    public final int[][] stars;
    public final int[][] lines;

    Constellation(String id, int color, int[][] stars, int[][] lines) {
        this.id = id;
        this.color = color;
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
