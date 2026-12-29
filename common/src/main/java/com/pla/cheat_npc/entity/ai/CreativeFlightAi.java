package com.pla.cheat_npc.entity.ai;

import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CreativeFlightAi {
    private CreativeFlightAi() {}

    public static Vec3 waypoint(PlayerNpcEntity npc, ServerLevel level, double flightHeight) {
        var random = npc.getRandom();
        for (int i = 0; i < 7; i++) {
            double x = npc.getX() + random.nextIntBetweenInclusive(-9, 9);
            double z = npc.getZ() + random.nextIntBetweenInclusive(-9, 9);
            double y = Mth.clamp(flightHeight + random.nextIntBetweenInclusive(-2, 6), level.getMinBuildHeight() + 2, level.getMaxBuildHeight() - 3);
            Vec3 point = new Vec3(x, y, z);
            AABB body = npc.getBoundingBox().move(point.subtract(npc.position()));
            if (loaded(level, body) && level.noCollision(npc, body)) return point;
        }
        return npc.position();
    }

    public static boolean loaded(ServerLevel level, AABB box) {
        return !level.isOutsideBuildHeight(BlockPos.containing(box.minX, box.minY, box.minZ))
                && !level.isOutsideBuildHeight(BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                && level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))
                && level.getWorldBorder().isWithinBounds(box);
    }

    public static void move(PlayerNpcEntity npc, ServerLevel level) {
        Vec3 velocity = npc.getDeltaMovement();
        if (loaded(level, npc.getBoundingBox().expandTowards(velocity))) {
            npc.move(MoverType.SELF, velocity);
        } else {
            npc.setDeltaMovement(Vec3.ZERO);
        }
        npc.fallDistance = 0.0F;
    }
}

