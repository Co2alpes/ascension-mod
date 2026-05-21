package fr.cathay.mod.registry;

import fr.cathay.mod.CathayMod;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.client.SkillNode;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Optional;

import net.neoforged.api.distmarker.Dist;

public class SkillTreeRegistry {
    private static final Map<ManaData.Race, List<SkillNode>> RACE_TREES = new HashMap<>();
    private static final Map<ManaData.PlayerClass, List<SkillNode>> CLASS_TREES = new HashMap<>();
    private static final Map<ManaData.Race, List<SkillNode>> RACE_TREES_SERVER = new HashMap<>();
    private static final Map<ManaData.PlayerClass, List<SkillNode>> CLASS_TREES_SERVER = new HashMap<>();

    public static void loadTrees(ResourceManager resourceManager, boolean isServer) {
        Map<ManaData.Race, List<SkillNode>> raceMap = isServer ? RACE_TREES_SERVER : RACE_TREES;
        Map<ManaData.PlayerClass, List<SkillNode>> classMap = isServer ? CLASS_TREES_SERVER : CLASS_TREES;

        raceMap.clear();
        classMap.clear();

        for (ManaData.Race race : ManaData.Race.values()) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, race.getSerializedName() + ".json");
            loadTree(resourceManager, "skill_trees/races", location).ifPresent(nodes -> raceMap.put(race, nodes));
        }

        for (ManaData.PlayerClass playerClass : ManaData.PlayerClass.values()) {
            if (playerClass == ManaData.PlayerClass.NONE) continue;
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, playerClass.getSerializedName() + ".json");
            loadTree(resourceManager, "skill_trees/classes", location).ifPresent(nodes -> classMap.put(playerClass, nodes));
        }
    }

    private static Optional<List<SkillNode>> loadTree(ResourceManager resourceManager, String directory, ResourceLocation location) {
        // En NeoForge 1.21, listResources est préférable ou l'utilisation correcte du ResourceLocation.
        // Si les fichiers sont dans data/cathaymod/skill_trees/races/humain.json,
        // le chemin pour le ResourceManager (server side) est souvent résolu via un gestionnaire spécifique.
        // Pour loadTree, on va essayer de charger directement.
        
        ResourceLocation fullPath = location.withPrefix(directory + "/");
        Optional<Resource> resource = resourceManager.getResource(fullPath);
        if (resource.isPresent()) {
            try (Reader reader = new InputStreamReader(resource.get().open())) {
                JsonElement json = JsonParser.parseReader(reader);
                Optional<List<SkillNode>> result = SkillNode.CODEC.listOf().parse(JsonOps.INSTANCE, json).result();
                if (result.isEmpty()) {
                    CathayMod.LOGGER.error("Failed to parse skill tree from {}: Result is empty", fullPath);
                }
                return result;
            } catch (Exception e) {
                CathayMod.LOGGER.error("Failed to load skill tree from {}: {}", fullPath, e.getMessage());
                e.printStackTrace();
            }
        } else {
            CathayMod.LOGGER.warn("Skill tree resource not found: {}", fullPath);
        }
        return Optional.empty();
    }

    public static List<SkillNode> getRaceTree(ManaData.Race race) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist == Dist.CLIENT) {
            if (RACE_TREES.isEmpty()) {
                loadTrees(Minecraft.getInstance().getResourceManager(), false);
                // Si c'est toujours vide, on essaie de charger depuis assets si data a échoué
                if (RACE_TREES.isEmpty()) {
                    loadTreesFallback(Minecraft.getInstance().getResourceManager());
                }
            }
            return RACE_TREES.getOrDefault(race, List.of());
        } else {
            return RACE_TREES_SERVER.getOrDefault(race, List.of());
        }
    }

    public static List<SkillNode> getClassTree(ManaData.PlayerClass playerClass) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist == Dist.CLIENT) {
            if (CLASS_TREES.isEmpty()) {
                loadTrees(Minecraft.getInstance().getResourceManager(), false);
                // Si c'est toujours vide, on essaie de charger depuis assets si data a échoué
                if (CLASS_TREES.isEmpty()) {
                    loadTreesFallback(Minecraft.getInstance().getResourceManager());
                }
            }
            return CLASS_TREES.getOrDefault(playerClass, List.of());
        } else {
            return CLASS_TREES_SERVER.getOrDefault(playerClass, List.of());
        }
    }

    public static List<ResourceLocation> getRaceSkillIds(ManaData.Race race) {
        return getRaceTree(race).stream()
                .map(SkillNode::id)
                .filter(id -> id.contains(":"))
                .map(ResourceLocation::parse)
                .toList();
    }

    public static List<ResourceLocation> getClassSkillIds(ManaData.PlayerClass playerClass) {
        return getClassTree(playerClass).stream()
                .map(SkillNode::id)
                .filter(id -> id.contains(":"))
                .map(ResourceLocation::parse)
                .toList();
    }

    private static void loadTreesFallback(ResourceManager resourceManager) {
        CathayMod.LOGGER.info("Attempting fallback skill tree loading from assets...");
        for (ManaData.Race race : ManaData.Race.values()) {
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, race.getSerializedName() + ".json");
            // Les assets sont chargés différemment par le client
            loadTree(resourceManager, "skill_trees/races", location).ifPresent(nodes -> RACE_TREES.put(race, nodes));
        }

        for (ManaData.PlayerClass playerClass : ManaData.PlayerClass.values()) {
            if (playerClass == ManaData.PlayerClass.NONE) continue;
            ResourceLocation location = ResourceLocation.fromNamespaceAndPath(CathayMod.MODID, playerClass.getSerializedName() + ".json");
            loadTree(resourceManager, "skill_trees/classes", location).ifPresent(nodes -> CLASS_TREES.put(playerClass, nodes));
        }
    }

    public static void loadTreesServer(ResourceManager resourceManager) {
        loadTrees(resourceManager, true);
    }
}
