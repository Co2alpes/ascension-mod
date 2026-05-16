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

public record SkillData(List<ResourceLocation> learnedSkills, Map<Integer, ResourceLocation> bindings, Map<ResourceLocation, Integer> cooldowns, SkillTicks ticks, boolean isMeditating, boolean isCombatFocusActive, boolean isFlyingSwordActive, Optional<ResourceLocation> channelingSkill) {
    public static final SkillData EMPTY = new SkillData(new ArrayList<>(), new HashMap<>(), new HashMap<>(), SkillTicks.EMPTY, false, false, false, Optional.empty());
    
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
            ResourceLocation.CODEC.optionalFieldOf("channelingSkill").forGetter(SkillData::channelingSkill)
    ).apply(instance, (learned, bindings, cooldowns, ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill) -> {
        Map<Integer, ResourceLocation> intMap = new HashMap<>();
        bindings.forEach((k, v) -> intMap.put(Integer.parseInt(k), v));
        return new SkillData(learned, intMap, new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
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
            return new SkillData(newList, new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
        }
        return this;
    }

    public SkillData bind(int slot, ResourceLocation effectId) {
        Map<Integer, ResourceLocation> newBindings = new HashMap<>(bindings);
        newBindings.put(slot, effectId);
        return new SkillData(new ArrayList<>(learnedSkills), newBindings, new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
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
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), newCooldowns, ticks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startCombo(int targetId, int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(totalTicks, targetId, ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startPlumBlossom(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), totalTicks, ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startMultiStrike(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), totalTicks, ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startMultiFistStrike(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), totalTicks, ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startSwordReinforcement(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), totalTicks, ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startFistReinforcement(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), totalTicks, ticks.meditationTicks(), ticks.channelingTicks(), ticks.dragonBreathTicks()), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData startDragonBreath(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), 
            new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks(), totalTicks), 
            isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData setMeditating(boolean meditating) {
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), meditating ? ticks.meditationTicks() : 0, ticks.channelingTicks(), ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, meditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData tickMeditation() {
        if (!isMeditating) return this;
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks() + 1, ticks.channelingTicks(), ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData resetMeditationTicks() {
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), 0, ticks.channelingTicks(), ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
    }

    public SkillData setCombatFocusActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, active, isFlyingSwordActive, channelingSkill);
    }

    public SkillData setFlyingSwordActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), ticks, isMeditating, isCombatFocusActive, active, channelingSkill);
    }

    public SkillData setChanneling(ResourceLocation effectId) {
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), 0, ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, Optional.ofNullable(effectId));
    }

    public SkillData tickChanneling() {
        if (channelingSkill.isEmpty()) return this;
        SkillTicks newTicks = new SkillTicks(ticks.comboTicks(), ticks.comboTargetId(), ticks.plumBlossomTicks(), ticks.multiStrikeTicks(), ticks.multiFistStrikeTicks(), ticks.swordReinforcementTicks(), ticks.fistReinforcementTicks(), ticks.meditationTicks(), ticks.channelingTicks() + 1, ticks.dragonBreathTicks());
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), newTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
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
            return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), newCooldowns, nextTicks, isMeditating, isCombatFocusActive, isFlyingSwordActive, channelingSkill);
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
}
