package fr.cathay.mod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SkillTicks(int comboTicks, int comboTargetId, int plumBlossomTicks, int multiStrikeTicks, int multiFistStrikeTicks, int swordReinforcementTicks, int fistReinforcementTicks, int meditationTicks, int channelingTicks, int dragonBreathTicks) {
    public static final SkillTicks EMPTY = new SkillTicks(0, -1, 0, 0, 0, 0, 0, 0, 0, 0);

    public static final Codec<SkillTicks> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("comboTicks").forGetter(SkillTicks::comboTicks),
            Codec.INT.fieldOf("comboTargetId").forGetter(SkillTicks::comboTargetId),
            Codec.INT.fieldOf("plumBlossomTicks").forGetter(SkillTicks::plumBlossomTicks),
            Codec.INT.fieldOf("multiStrikeTicks").forGetter(SkillTicks::multiStrikeTicks),
            Codec.INT.fieldOf("multiFistStrikeTicks").forGetter(SkillTicks::multiFistStrikeTicks),
            Codec.INT.fieldOf("swordReinforcementTicks").forGetter(SkillTicks::swordReinforcementTicks),
            Codec.INT.fieldOf("fistReinforcementTicks").forGetter(SkillTicks::fistReinforcementTicks),
            Codec.INT.fieldOf("meditationTicks").forGetter(SkillTicks::meditationTicks),
            Codec.INT.fieldOf("channelingTicks").forGetter(SkillTicks::channelingTicks),
            Codec.INT.fieldOf("dragonBreathTicks").forGetter(SkillTicks::dragonBreathTicks)
    ).apply(instance, SkillTicks::new));

    public SkillTicks tick() {
        return new SkillTicks(
                Math.max(0, comboTicks - 1),
                comboTicks > 1 ? comboTargetId : -1,
                Math.max(0, plumBlossomTicks - 1),
                Math.max(0, multiStrikeTicks - 1),
                Math.max(0, multiFistStrikeTicks - 1),
                Math.max(0, swordReinforcementTicks - 1),
                Math.max(0, fistReinforcementTicks - 1),
                meditationTicks, // Géré séparément si actif
                channelingTicks, // Géré séparément si actif
                Math.max(0, dragonBreathTicks - 1)
        );
    }
}
