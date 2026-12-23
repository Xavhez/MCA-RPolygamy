package com.xavie.mcapolygamy.config;

import com.xavie.mcapolygamy.data.PolygamyData;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Snapshot of world-wide polygamy settings shared between server, client GUI, and commands.
 */
public record PolygamySettings(
        int maxSpouses,
        boolean pluralRingsProgression,
        int pluralEngagementHearts,
        int pluralWeddingHearts,
        boolean jealousyOnWedding,
        boolean personalityAffectsJealousy,
        int villagerPolygamyMode,
        boolean allowSelectiveDivorceDeed,
        int jealousyIntensityPercent,
        int engagementReductionPercent,
        boolean minHeartsProtectionEnabled,
        int minHeartsFloor,
        int jealousyMemoryDays,
        int reassureCooldownMinutes,
        boolean largeFamilyReduction,
        boolean strictReassurance
) {
    public PolygamySettings {
        maxSpouses = maxSpouses < 0 ? -1 : Math.min(100, maxSpouses);
        pluralEngagementHearts = Math.max(50, Math.min(300, pluralEngagementHearts));
        pluralWeddingHearts = Math.max(100, Math.min(500, pluralWeddingHearts));
        villagerPolygamyMode = Math.max(0, Math.min(3, villagerPolygamyMode));
        jealousyIntensityPercent = Math.max(0, Math.min(100, jealousyIntensityPercent));
        engagementReductionPercent = Math.max(0, Math.min(100, engagementReductionPercent));
        minHeartsFloor = Math.max(0, Math.min(150, minHeartsFloor));
        jealousyMemoryDays = Math.max(1, Math.min(30, jealousyMemoryDays));
        reassureCooldownMinutes = Math.max(0, Math.min(60, reassureCooldownMinutes));
    }

    public static PolygamySettings defaults() {
        return freeLove();
    }

    public static PolygamySettings freeLove() {
        return new PolygamySettings(-1, false, 80, 150, false, false, 0, false, 75, 50, true, 40, 1, 2, true, false);
    }

    public static PolygamySettings balancedLove() {
        return new PolygamySettings(-1, true, 80, 150, true, true, 1, true, 75, 50, true, 40, 1, 2, true, false);
    }

    public static PolygamySettings complexLove() {
        return new PolygamySettings(-1, true, 100, 200, true, true, 2, true, 100, 35, true, 20, 3, 5, false, true);
    }

    public static PolygamySettings fromData(PolygamyData data) {
        return new PolygamySettings(
                data.getMaxSpouses(),
                data.isPluralRingsProgression(),
                data.getPluralEngagementHearts(),
                data.getPluralWeddingHearts(),
                data.isJealousyOnWedding(),
                data.isPersonalityAffectsJealousy(),
                data.getVillagerPolygamyMode().id(),
                data.isAllowSelectiveDivorceDeed(),
                data.getJealousyIntensityPercent(),
                data.getEngagementReductionPercent(),
                data.isMinHeartsProtectionEnabled(),
                data.getMinHeartsFloor(),
                data.getJealousyMemoryDays(),
                data.getReassureCooldownMinutes(),
                data.isLargeFamilyReduction(),
                data.isStrictReassurance()
        );
    }

    public void applyToData(PolygamyData data) {
        data.setMaxSpouses(maxSpouses);
        data.setPluralRingsProgression(pluralRingsProgression);
        data.setPluralEngagementHearts(pluralEngagementHearts);
        data.setPluralWeddingHearts(pluralWeddingHearts);
        data.setJealousyOnWedding(jealousyOnWedding);
        data.setPersonalityAffectsJealousy(personalityAffectsJealousy);
        data.setVillagerPolygamyMode(PolygamyData.VillagerPolygamyMode.byId(villagerPolygamyMode));
        data.setAllowSelectiveDivorceDeed(allowSelectiveDivorceDeed);
        data.setJealousyIntensityPercent(jealousyIntensityPercent);
        data.setEngagementReductionPercent(engagementReductionPercent);
        data.setMinHeartsProtectionEnabled(minHeartsProtectionEnabled);
        data.setMinHeartsFloor(minHeartsFloor);
        data.setJealousyMemoryDays(jealousyMemoryDays);
        data.setReassureCooldownMinutes(reassureCooldownMinutes);
        data.setLargeFamilyReduction(largeFamilyReduction);
        data.setStrictReassurance(strictReassurance);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(maxSpouses);
        buf.writeBoolean(pluralRingsProgression);
        buf.writeInt(pluralEngagementHearts);
        buf.writeInt(pluralWeddingHearts);
        buf.writeBoolean(jealousyOnWedding);
        buf.writeBoolean(personalityAffectsJealousy);
        buf.writeInt(villagerPolygamyMode);
        buf.writeBoolean(allowSelectiveDivorceDeed);
        buf.writeInt(jealousyIntensityPercent);
        buf.writeInt(engagementReductionPercent);
        buf.writeBoolean(minHeartsProtectionEnabled);
        buf.writeInt(minHeartsFloor);
        buf.writeInt(jealousyMemoryDays);
        buf.writeInt(reassureCooldownMinutes);
        buf.writeBoolean(largeFamilyReduction);
        buf.writeBoolean(strictReassurance);
    }

    public static PolygamySettings read(FriendlyByteBuf buf) {
        return new PolygamySettings(
                buf.readInt(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readInt(),
                buf.readInt(),
                buf.readInt(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }
}
