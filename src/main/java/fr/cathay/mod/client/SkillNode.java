package fr.cathay.mod.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import java.util.List;

import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

public record SkillNode(
    String id,
    Component name,
    Component description,
    int x,
    int y,
    List<String> parents,
    float manaRequirement,
    int expCost,
    Map<String, Double> stats
) {
    public SkillNode {
        if (stats == null) stats = new HashMap<>();
    }

    public static final Codec<SkillNode> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(SkillNode::id),
            ComponentSerialization.CODEC.fieldOf("name").forGetter(SkillNode::name),
            ComponentSerialization.CODEC.fieldOf("description").forGetter(SkillNode::description),
            Codec.INT.fieldOf("x").forGetter(SkillNode::x),
            Codec.INT.fieldOf("y").forGetter(SkillNode::y),
            Codec.STRING.listOf().fieldOf("parents").forGetter(SkillNode::parents),
            Codec.FLOAT.fieldOf("manaRequirement").forGetter(SkillNode::manaRequirement),
            Codec.INT.fieldOf("expCost").forGetter(SkillNode::expCost),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("stats", new HashMap<>()).forGetter(SkillNode::stats)
    ).apply(instance, SkillNode::new));
}
