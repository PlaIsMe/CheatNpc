package com.pla.cheat_npc.entity;

import com.pla.cheat_npc.config.CheatConfig;
import com.pla.smart_npc.entity.PlayerNpcEntity;
import net.minecraft.nbt.CompoundTag;

public final class CheatNpcState {
    private static final String KEY = "CheatNpc";
    private boolean creative;
    private boolean creativeAssigned;
    private boolean ringsAssigned;
    private boolean ringGrantPending;
    private long nextRingCastTime;
    private long nextLimbAttemptTime;
    private boolean landing;

    public interface Holder {
        CheatNpcState cheatNpcState();
        boolean cheatNpcAttack(PlayerNpcEntity target);
    }

    public static CheatNpcState of(PlayerNpcEntity npc) {
        return ((Holder) npc).cheatNpcState();
    }

    public boolean creative() {
        return creative;
    }

    public boolean ringGrantPending() {
        return ringGrantPending;
    }

    public boolean landing() {
        return landing;
    }

    public void finishLanding() {
        landing = false;
    }

    public void setCreative(PlayerNpcEntity npc, boolean enabled) {
        creativeAssigned = true;
        if (creative != enabled) {
            creative = enabled;
            landing = !enabled && !npc.onGround() && !npc.isInWater();
            npc.getNavigation().stop();
            npc.setTarget(null);
            npc.fallDistance = 0.0F;
        }
    }

    public void assignCreative(PlayerNpcEntity npc) {
        if (!creativeAssigned) {
            setCreative(npc, npc.getRandom().nextDouble() < CheatConfig.get().creativeChance());
        }
    }

    public void assignRings(PlayerNpcEntity npc) {
        if (!ringsAssigned) {
            ringsAssigned = true;
            ringGrantPending = npc.getRandom().nextDouble() < CheatConfig.get().tenRingsChance();
        }
    }

    public void finishRingGrant() {
        ringsAssigned = true;
        ringGrantPending = false;
    }

    public boolean ringCastReady(long now) {
        return now >= nextRingCastTime;
    }

    public void deferRingCast(long endTime) {
        nextRingCastTime = endTime;
    }

    public long nextLimbAttemptTime() {
        return nextLimbAttemptTime;
    }

    public void deferLimbAttempt(long endTime) {
        nextLimbAttemptTime = endTime;
    }

    public void save(CompoundTag root) {
        CompoundTag tag = new CompoundTag();
        if (creativeAssigned) tag.putBoolean("Creative", creative);
        if (ringsAssigned) tag.putBoolean("RingGrantPending", ringGrantPending);
        if (nextRingCastTime > 0) tag.putLong("NextRingCastTime", nextRingCastTime);
        if (nextLimbAttemptTime > 0) tag.putLong("NextLimbAttemptTime", nextLimbAttemptTime);
        if (landing) tag.putBoolean("Landing", true);
        root.put(KEY, tag);
    }

    public void load(CompoundTag root) {
        CompoundTag tag = root.getCompound(KEY);
        creativeAssigned = tag.contains("Creative");
        creative = tag.getBoolean("Creative");
        ringsAssigned = tag.contains("RingGrantPending") || tag.contains("TenRings");
        ringGrantPending = tag.getBoolean("RingGrantPending");
        nextRingCastTime = tag.getLong("NextRingCastTime");
        nextLimbAttemptTime = tag.getLong("NextLimbAttemptTime");
        landing = tag.getBoolean("Landing");
    }
}


