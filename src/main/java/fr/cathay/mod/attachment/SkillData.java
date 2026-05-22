package fr.cathay.mod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public record SkillData(List<ResourceLocation> learnedSkills, Map<Integer, ResourceLocation> bindings, Map<ResourceLocation, Integer> cooldowns, SkillTicks ticks, boolean isMeditating, boolean isCombatFocusActive, boolean isFlyingSwordActive, Optional<ResourceLocation> channelingSkill, boolean isLightningStrikeActive, Optional<UUID> lightningStrikeTargetUUID, int lightningStrikeTicks, Optional<UUID> mirrorDimensionEntityUUID) {
    public static final SkillData EMPTY = new SkillData(new ArrayList<>(), new HashMap<>(), new HashMap<>(), SkillTicks.EMPTY, false, false, false, Optional.empty(), false, Optional.empty(), 0, Optional.empty());
    
    public static final Codec<SkillData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().fieldOf("learnedSkills").forGetter(SkillData::learnedSkills),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC).fieldOf("bindings").forGetter(data -> {
                Map<String, ResourceLocation> stringMap = new HashMap<>();
                data.bindings().forEach((k, v) -> stringMap.put(k.toString(), v));
                return stringMap;
            }),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).fieldOf("cooldowns").forGetter(SkillData::cooldowns),
            SkillTicks.CODEC.fieldOf("ticks").forGetter(SkillData::ticks),
            Codec.BOOL.fieldOf("isMeditating").forGetter(SkillData::isMeditating),
            Codec.BOOL.fieldOf("isCombatFocusActive").forGetter(SkillData::isCombatFocusActive),
            Codec.BOOL.fieldOf("isFlyingSwordActive").forGetter(SkillData::isFlyingSwordActive),
            ResourceLocation.CODEC.optionalFieldOf("channelingSkill").forGetter(SkillData::channelingSkill),
            Codec.BOOL.optionalFieldOf("isLightningStrikeActive", false).forGetter(SkillData::isLightningStrikeActive),
            Codec.STRING.optionalFieldOf("lightningStrikeTargetUUID").forGetter(data -> data.lightningStrikeTargetUUID().map(UUID::toString)),
            Codec.INT.optionalFieldOf("lightningStrikeTicks", 0).forGetter(SkillData::lightningStrikeTicks),
            Codec.STRING.optionalFieldOf("mirrorDimensionEntityUUID").forGetter(data -> data.mirrorDimensionEntityUUID().map(UUID::toString))
    ).apply(instance, (learned, bindings, cooldowns, ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, targetUUID, lightningTicks, mirrorDimensionUUID) -> {
        Map<Integer, ResourceLocation> intMap = new HashMap<>();
        bindings.forEach((k, v) -> intMap.put(Integer.parseInt(k), v));
        Optional<UUID> uuid = targetUUID.map(UUID::fromString);
        Optional<UUID> mirrorUUID = mirrorDimensionUUID.map(UUID::fromString);
        return new SkillData(learned, intMap, new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, uuid, lightningTicks, mirrorUUID);
    }));

    public boolean hasSkill(MobEffect effect) {
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        return id != null && learnedSkills.contains(id);
    }

    public SkillData learn(MobEffect effect) {
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        if (id != null && !learnedSkills.contains(id)) {
            List<ResourceLocation> newList = new ArrayList<>(learnedSkills);
            newList.add(id);
            return new SkillData(newList, new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
        }
        return this;
    }

    public SkillData forget(MobEffect effect) {
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        if (id != null && learnedSkills.contains(id)) {
            List<ResourceLocation> newList = new ArrayList<>(learnedSkills);
            newList.remove(id);

            // Retirer aussi les bindings associés
            Map<Integer, ResourceLocation> newBindings = new HashMap<>(bindings);
            newBindings.entrySet().removeIf(entry -> entry.getValue().equals(id));

            return new SkillData(newList, newBindings, new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
        }
        return this;
    }

    public SkillData setLightningStrikeActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, active, active ? lightningStrikeTargetUUID : Optional.empty(), active ? 100 : 0, mirrorDimensionEntityUUID);
    }

    public SkillData setLightningStrikeTarget(UUID targetUUID) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, Optional.ofNullable(targetUUID), lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData tickLightningStrike() {
        if (!isLightningStrikeActive || lightningStrikeTicks <= 0) return this;
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks - 1, mirrorDimensionEntityUUID);
    }

    public SkillData bind(int slot, ResourceLocation effectId) {
        Map<Integer, ResourceLocation> newBindings = new HashMap<>(bindings);
        newBindings.put(slot, effectId);
        return new SkillData(new ArrayList<>(learnedSkills), newBindings, new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public int getCooldown(ResourceLocation effectId) {
        return cooldowns.getOrDefault(effectId, 0);
    }

    public SkillData setCooldown(ResourceLocation effectId, int cooldownTicks) {
        Map<ResourceLocation, Integer> newCooldowns = new HashMap<>(cooldowns);
        if (cooldownTicks > 0) {
            newCooldowns.put(effectId, cooldownTicks);
        } else {
            newCooldowns.remove(effectId);
        }
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), newCooldowns, ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startCombo(int targetId, int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(totalTicks, targetId, ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startPlumBlossom(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), totalTicks, ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startMultiStrike(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), totalTicks, ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startMultiFistStrike(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), totalTicks, ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startSwordReinforcement(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), totalTicks, ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startFistReinforcement(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), totalTicks, ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData startDragonBreath(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns),
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), totalTicks),
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData setMeditating(boolean meditating) {
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), meditating ? ticks.meditationTicks() : 0, ticks.channelingTicks(), ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, meditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData tickMeditation() {
        if (!isMeditating) return this;
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks() + 1, ticks.channelingTicks(), ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData resetMeditationTicks() {
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), 0, ticks.channelingTicks(), ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData setCombatFocusActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, active, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData setFlyingSwordActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, active, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData setChanneling(ResourceLocation effectId) {
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), 0, ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, Optional.ofNullable(effectId), isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData tickChanneling() {
        if (channelingSkill.isEmpty()) return this;
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks() + 1, ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
    }

    public SkillData tickCooldowns() {
        Map<ResourceLocation, Integer> newCooldowns = new HashMap<>();
        boolean changed = false;
        for (Map.Entry<ResourceLocation, Integer> entry : cooldowns.entrySet()) {
            if (entry.getValue() > 1) {
                newCooldowns.put(entry.getKey(), entry.getValue() - 1);
                changed = true;
            } else {
                changed = true;
            }
        }
        
        SkillTicks nextTicks = ticks.tick();
        if (nextTicks != ticks) changed = true;

        if (changed) {
            return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), newCooldowns, nextTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, mirrorDimensionEntityUUID);
        }
        return this;
    }

    // Compatibilité getters
    public int comboTicks() { return ticks.comboTicks(); }
    public int comboTargetId() { return ticks.comboTargetId(); }
    public int plumBlossomTicks() { return ticks.plumBlossomTicks(); }
    public int multiStrikeTicks() { return ticks.multiStrikeTicks(); }
    public int multiFistStrikeTicks() { return ticks.multiFistStrikeTicks(); }
    public int swordReinforcementTicks() { return ticks.swordReinforcementTicks(); }
    public int fistReinforcementTicks() { return ticks.fistReinforcementTicks(); }
    public int meditationTicks() { return ticks.meditationTicks(); }
    public int channelingTicks() { return ticks.channelingTicks(); }
    public int dragonBreathTicks() { return ticks.dragonBreathTicks(); }

    public SkillData setMirrorDimensionEntity(UUID entityUUID) {
        return new SkillData(learnedSkills, bindings, cooldowns, ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, Optional.of(entityUUID));
    }

    public SkillData clearMirrorDimensionEntity() {
        return new SkillData(learnedSkills, bindings, cooldowns, ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill, isLightningStrikeActive, lightningStrikeTargetUUID, lightningStrikeTicks, Optional.empty());
    }

    public boolean hasMirrorDimension() {
        return mirrorDimensionEntityUUID.isPresent();
    }
}
