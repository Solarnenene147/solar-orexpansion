package com.orexpansion.item.weapon.phantomitereaper;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Dạng hư ảnh: vẫn đi trên mặt đất, không bay được, xuyên được tường ngang nhưng không xuyên sàn / trần.
 * Va chạm ngang bị tắt (noPhysics) còn va chạm dọc được tự xử lý ở đây, dùng chung cho client và server.
 * Gọi mỗi tick, sau khi Player.tick đã đặt lại noPhysics và trước khi di chuyển.
 */
final class PhantomWalk {

    private static final double EPS = 1.0E-3;

    private PhantomWalk() {}

    static void tick(Player player) {
        player.noPhysics = true;
        player.setForcedPose(Pose.STANDING);
        player.fallDistance = 0;
        player.getAbilities().flying = false;

        AABB box = player.getBoundingBox();
        Vec3 motion = player.getDeltaMovement();
        double dy = motion.y;

        if (dy <= 0) {
            // Tìm mặt sàn ngay dưới chân: chỉ tính khối có mặt trên nằm ở / dưới chân (khối đang chắn ngang thì bỏ qua).
            double reach = Math.max(-dy, 0.0) + 0.02;
            AABB slab = new AABB(box.minX, box.minY - reach, box.minZ, box.maxX, box.minY + EPS, box.maxZ);
            double floor = Double.NEGATIVE_INFINITY;
            for (VoxelShape shape : blocks(player, slab)) {
                for (AABB part : shape.toAabbs()) {
                    double top = part.maxY;
                    if (top <= box.minY + EPS && top >= box.minY - reach && overlapsXZ(part, box)) {
                        floor = Math.max(floor, top);
                    }
                }
            }
            if (floor > Double.NEGATIVE_INFINITY) {
                if (box.minY + dy < floor) player.setDeltaMovement(motion.x, floor - box.minY, motion.z);
                player.setOnGround(true);
                return;
            }
            player.setOnGround(false);
            return;
        }

        // Đang nhảy lên: chặn bởi trần
        AABB slab = new AABB(box.minX, box.maxY - EPS, box.minZ, box.maxX, box.maxY + dy + 0.02, box.maxZ);
        double ceiling = Double.POSITIVE_INFINITY;
        for (VoxelShape shape : blocks(player, slab)) {
            for (AABB part : shape.toAabbs()) {
                double bottom = part.minY;
                if (bottom >= box.maxY - EPS && overlapsXZ(part, box)) ceiling = Math.min(ceiling, bottom);
            }
        }
        if (ceiling < Double.POSITIVE_INFINITY && box.maxY + dy > ceiling) {
            player.setDeltaMovement(motion.x, Math.max(0.0, ceiling - box.maxY), motion.z);
        }
        player.setOnGround(false);
    }

    private static boolean overlapsXZ(AABB part, AABB box) {
        return part.maxX > box.minX + EPS && part.minX < box.maxX - EPS
                && part.maxZ > box.minZ + EPS && part.minZ < box.maxZ - EPS;
    }

    private static List<VoxelShape> blocks(Player player, AABB area) {
        List<VoxelShape> out = new ArrayList<>();
        for (VoxelShape shape : player.level().getBlockCollisions(player, area)) out.add(shape);
        return out;
    }
}
