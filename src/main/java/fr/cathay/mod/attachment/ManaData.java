package fr.cathay.mod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

public record ManaData(float mana, float maxMana, Race race, PlayerClass playerClass, float powerMultiplier) {
    public static final ManaData DEFAULT = new ManaData(100.0f, 100.0f, Race.HUMAN, PlayerClass.NONE, 1.0f);

    public static final Codec<ManaData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("mana").forGetter(ManaData::mana),
            Codec.FLOAT.fieldOf("maxMana").forGetter(ManaData::maxMana),
            Race.CODEC.fieldOf("race").forGetter(ManaData::race),
            PlayerClass.CODEC.fieldOf("playerClass").forGetter(ManaData::playerClass),
            Codec.FLOAT.optionalFieldOf("powerMultiplier", 1.0f).forGetter(ManaData::powerMultiplier)
    ).apply(instance, ManaData::new));

    public enum Race implements StringRepresentable {
        HUMAN("humain"),
        DRAGON("dragon");

        public static final Codec<Race> CODEC = StringRepresentable.fromEnum(Race::values);
        private final String name;

        Race(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        public String getDisplayName() {
            return name.substring(0, 1).toUpperCase() + name.substring(1);
        }
    }

    public enum PlayerClass implements StringRepresentable {
        NONE("aucun"),
        MARTIAL_ARTIST("artiste_martial"),
        MAGE("mage"),
        SWORDSMAN("epeiste"),
        EXORCIST("exorciste"),
        METAL_MAGE("mage_metal"),
        FIRE_MAGE("mage_feu"),
        STORM_MAGE("mage_tempete");

        public static final Codec<PlayerClass> CODEC = StringRepresentable.fromEnum(PlayerClass::values);
        private final String name;

        PlayerClass(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        public String getDisplayName() {
            return name.substring(0, 1).toUpperCase() + name.substring(1);
        }
    }

    public ManaData withMana(float newMana) {
        return new ManaData(Math.max(0, Math.min(newMana, maxMana)), maxMana, race, playerClass, powerMultiplier);
    }

    public ManaData withMaxMana(float newMaxMana) {
        return new ManaData(Math.min(mana, newMaxMana), newMaxMana, race, playerClass, powerMultiplier);
    }

    public ManaData withRace(Race newRace) {
        return new ManaData(mana, maxMana, newRace, playerClass, powerMultiplier);
    }

    public ManaData withClass(PlayerClass newClass) {
        return new ManaData(mana, maxMana, race, newClass, powerMultiplier);
    }

    public ManaData withPowerMultiplier(float newMultiplier) {
        return new ManaData(mana, maxMana, race, playerClass, newMultiplier);
    }

    public ManaData add(float amount) {
        return withMana(mana + amount);
    }

    public ManaData subtract(float amount) {
        return withMana(mana - amount);
    }

    public String getTierName() {
        if (maxMana >= 1000000) return "Domaine Naturel";
        if (maxMana >= 80000) return "Royaume de la vie et de la mort";
        if (maxMana >= 40000) return "Royaume Profond";
        if (maxMana >= 20000) return "Royaume sans restriction";
        if (maxMana >= 10000) return "Transcendant";
        if (maxMana >= 5000) return "Ascendant";
        if (maxMana >= 1000) return "Première étape";
        if (maxMana >= 500) return "Deuxième étape";
        if (maxMana >= 100) return "Troisième étape";
        return "Novice";
    }
}
