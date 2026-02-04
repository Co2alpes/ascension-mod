package fr.cathay.mod;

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

public record SkillData(List<ResourceLocation> learnedSkills, Map<Integer, ResourceLocation> bindings, Map<ResourceLocation, Integer> cooldowns, int comboTicks, int comboTargetId, int plumBlossomTicks, boolean isMeditating, int meditationTicks, boolean isCombatFocusActive, boolean isFlyingSwordActive) {
    public static final SkillData EMPTY = new SkillData(new ArrayList<>(), new HashMap<>(), new HashMap<>(), 0, -1, 0, false, 0, false, false);
    
    public static final Codec<SkillData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().fieldOf("learnedSkills").forGetter(SkillData::learnedSkills),
            Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC).fieldOf("bindings").forGetter(data -> {
                Map<String, ResourceLocation> stringMap = new HashMap<>();
                data.bindings().forEach((k, v) -> stringMap.put(k.toString(), v));
                return stringMap;
            }),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).fieldOf("cooldowns").forGetter(SkillData::cooldowns),
            Codec.INT.fieldOf("comboTicks").forGetter(SkillData::comboTicks),
            Codec.INT.fieldOf("comboTargetId").forGetter(SkillData::comboTargetId),
            Codec.INT.fieldOf("plumBlossomTicks").forGetter(SkillData::plumBlossomTicks),
            Codec.BOOL.fieldOf("isMeditating").forGetter(SkillData::isMeditating),
            Codec.INT.fieldOf("meditationTicks").forGetter(SkillData::meditationTicks),
            Codec.BOOL.fieldOf("isCombatFocusActive").forGetter(SkillData::isCombatFocusActive),
            Codec.BOOL.fieldOf("isFlyingSwordActive").forGetter(SkillData::isFlyingSwordActive)
    ).apply(instance, (learned, bindings, cooldowns, comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive) -> {
        Map<Integer, ResourceLocation> intMap = new HashMap<>();
        bindings.forEach((k, v) -> intMap.put(Integer.parseInt(k), v));
        return new SkillData(learned, intMap, new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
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
            return new SkillData(newList, new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
        }
        return this;
    }

    public SkillData bind(int slot, ResourceLocation effectId) {
        Map<Integer, ResourceLocation> newBindings = new HashMap<>(bindings);
        newBindings.put(slot, effectId);
        return new SkillData(new ArrayList<>(learnedSkills), newBindings, new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
    }

    public int getCooldown(ResourceLocation effectId) {
        return cooldowns.getOrDefault(effectId, 0);
    }

    public SkillData setCooldown(ResourceLocation effectId, int ticks) {
        Map<ResourceLocation, Integer> newCooldowns = new HashMap<>(cooldowns);
        if (ticks > 0) {
            newCooldowns.put(effectId, ticks);
        } else {
            newCooldowns.remove(effectId);
        }
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), newCooldowns, comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
    }

    public SkillData startCombo(int targetId, int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), totalTicks, targetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
    }

    public SkillData startPlumBlossom(int totalTicks) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, totalTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
    }

    public SkillData setMeditating(boolean meditating) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, meditating, meditating ? meditationTicks : 0, isCombatFocusActive, isFlyingSwordActive);
    }

    public SkillData tickMeditation() {
        if (!isMeditating) return this;
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks + 1, isCombatFocusActive, isFlyingSwordActive);
    }

    public SkillData resetMeditationTicks() {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, 0, isCombatFocusActive, isFlyingSwordActive);
    }

    public SkillData setCombatFocusActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, active, isFlyingSwordActive);
    }

    public SkillData setFlyingSwordActive(boolean active) {
        return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), new HashMap<>(cooldowns), comboTicks, comboTargetId, plumBlossomTicks, isMeditating, meditationTicks, isCombatFocusActive, active);
    }

    public SkillData tickCooldowns() {
        if (cooldowns.isEmpty() && comboTicks <= 0 && plumBlossomTicks <= 0) return this;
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
        
        int nextComboTicks = Math.max(0, comboTicks - 1);
        if (nextComboTicks != comboTicks) changed = true;

        int nextPlumTicks = Math.max(0, plumBlossomTicks - 1);
        if (nextPlumTicks != plumBlossomTicks) changed = true;

        if (changed) {
            return new SkillData(new ArrayList<>(learnedSkills), new HashMap<>(bindings), newCooldowns, nextComboTicks, comboTargetId, nextPlumTicks, isMeditating, meditationTicks, isCombatFocusActive, isFlyingSwordActive);
        }
        return this;
    }
}
