package fr.cathay.mod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.List;

public record SkillTreeData(List<String> unlockedNodes) {
    public static final SkillTreeData DEFAULT = new SkillTreeData(new ArrayList<>());

    public static final Codec<SkillTreeData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("unlockedNodes").forGetter(SkillTreeData::unlockedNodes)
    ).apply(instance, SkillTreeData::new));

    public boolean isUnlocked(String nodeId) {
        return unlockedNodes.contains(nodeId);
    }

    public SkillTreeData unlock(String nodeId) {
        if (!unlockedNodes.contains(nodeId)) {
            List<String> newList = new ArrayList<>(unlockedNodes);
            newList.add(nodeId);
            return new SkillTreeData(newList);
        }
        return this;
    }
}
