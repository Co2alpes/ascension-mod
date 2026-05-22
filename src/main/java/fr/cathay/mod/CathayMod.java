package fr.cathay.mod;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;
import fr.cathay.mod.client.screen.ProfileScreen;
import fr.cathay.mod.registry.SkillTreeRegistry;
import fr.cathay.mod.client.screen.SkillTreeScreen;
import fr.cathay.mod.client.screen.SkillScreen;
import fr.cathay.mod.attachment.ManaData;
import fr.cathay.mod.attachment.SkillData;
import fr.cathay.mod.attachment.SkillTreeData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import fr.cathay.mod.block.AlchemyFurnaceBlock;
import fr.cathay.mod.block.entity.AlchemyFurnaceBlockEntity;
import fr.cathay.mod.inventory.menu.AlchemyFurnaceMenu;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import fr.cathay.mod.client.gui.screen.AlchemyFurnaceScreen;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.registries.Registries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.world.effect.MobEffectInstance;
import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import fr.cathay.mod.recipe.AlchemyRecipe;
import net.neoforged.neoforge.network.PacketDistributor;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import fr.cathay.mod.effect.BlinkStrikeEffect;
import fr.cathay.mod.effect.ReinforcementEffect;
import fr.cathay.mod.network.ActivateSkillPacket;
import fr.cathay.mod.network.BindSkillPacket;
import fr.cathay.mod.network.SyncSkillsPacket;
import fr.cathay.mod.network.SyncManaPacket;
import fr.cathay.mod.network.SyncSkillTreePacket;
import fr.cathay.mod.network.UseBoundSkillPacket;
import fr.cathay.mod.network.MeditationPacket;
import fr.cathay.mod.network.FlyingSwordAttackPacket;
import fr.cathay.mod.network.UnlockSkillNodePacket;
import fr.cathay.mod.network.SyncCtrlStatePacket;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.server.level.ServerPlayer;

import fr.cathay.mod.command.ManaCommand;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(CathayMod.MODID)
public class CathayMod {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "cathaymod";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "examplemod" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "examplemod" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AlchemyRecipe>> ALCHEMY_RECIPE_TYPE = RECIPE_TYPES.register("alchemy", () -> AlchemyRecipe.Type.INSTANCE);
    public static final DeferredHolder<RecipeSerializer<?>, AlchemyRecipe.Serializer> ALCHEMY_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register("alchemy", () -> AlchemyRecipe.Serializer.INSTANCE);

    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MODID);

    public static final DeferredHolder<MobEffect, MobEffect> BLINK_STRIKE_EFFECT = MOB_EFFECTS.register("blink_strike", BlinkStrikeEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> MULTI_SWORD_STRIKE_EFFECT = MOB_EFFECTS.register("multi_sword_strike", fr.cathay.mod.effect.MultiSwordStrikeEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> MULTI_FIST_STRIKE_EFFECT = MOB_EFFECTS.register("multi_fist_strike", fr.cathay.mod.effect.MultiFistStrikeEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> REINFORCEMENT_EFFECT = MOB_EFFECTS.register("reinforcement", ReinforcementEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> COMBAT_FOCUS_EFFECT = MOB_EFFECTS.register("combat_focus", fr.cathay.mod.effect.CombatFocusEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> FLYING_SWORD_EFFECT = MOB_EFFECTS.register("flying_sword", fr.cathay.mod.effect.FlyingSwordEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> QI_SHOT_EFFECT = MOB_EFFECTS.register("qi_shot", fr.cathay.mod.effect.QiShotEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SWORD_REINFORCEMENT_EFFECT = MOB_EFFECTS.register("sword_reinforcement", fr.cathay.mod.effect.SwordReinforcementEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> FIST_REINFORCEMENT_EFFECT = MOB_EFFECTS.register("fist_reinforcement", fr.cathay.mod.effect.FistReinforcementEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LEAD_SKIN_EFFECT = MOB_EFFECTS.register("lead_skin", fr.cathay.mod.effect.LeadSkinEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> METAL_SPIKE_EFFECT = MOB_EFFECTS.register("metal_spike", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0x757575) {});
    public static final DeferredHolder<MobEffect, MobEffect> RUST_EFFECT = MOB_EFFECTS.register("rust", fr.cathay.mod.effect.RustEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> GOLD_TRANSMUTATION_EFFECT = MOB_EFFECTS.register("gold_transmutation", fr.cathay.mod.effect.GoldTransmutationEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> TRANSMUTATION_EFFECT = MOB_EFFECTS.register("transmutation", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xAAAAAA) {});
    public static final DeferredHolder<MobEffect, MobEffect> FIREBALL_EFFECT = MOB_EFFECTS.register("fireball", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xFF4500) {});
    public static final DeferredHolder<MobEffect, MobEffect> CLOAK_OF_FLAMES_EFFECT = MOB_EFFECTS.register("cloak_of_flames", fr.cathay.mod.effect.CloakOfFlamesEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> DRAGON_BREATH_EFFECT = MOB_EFFECTS.register("dragon_breath", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xFF8C00) {});
    public static final DeferredHolder<MobEffect, MobEffect> ASH_WALKER_EFFECT = MOB_EFFECTS.register("ash_walker", fr.cathay.mod.effect.AshWalkerEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LIGHTNING_STRIKE_EFFECT = MOB_EFFECTS.register("lightning_strike", fr.cathay.mod.effect.LightningStrikeEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> STORM_EFFECT = MOB_EFFECTS.register("storm", fr.cathay.mod.effect.StormEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> WITHER_GRASP_EFFECT = MOB_EFFECTS.register("wither_grasp", fr.cathay.mod.effect.WitherGraspEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> TORNADO_EFFECT = MOB_EFFECTS.register("tornado", fr.cathay.mod.effect.TornadoEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LIGHTNING_CHAIN_EFFECT = MOB_EFFECTS.register("lightning_chain", fr.cathay.mod.effect.LightningChainEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> CLONE_EFFECT = MOB_EFFECTS.register("clone", fr.cathay.mod.effect.CloneEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> BOLTS_OF_BALTHAKK_EFFECT = MOB_EFFECTS.register("bolts_of_balthakk", fr.cathay.mod.effect.BoltsOfBalthakkEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> CRIMSON_BANDS_EFFECT = MOB_EFFECTS.register("crimson_bands", fr.cathay.mod.effect.CrimsonBandsEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> MIRROR_DIMENSION_EFFECT = MOB_EFFECTS.register("mirror_dimension", fr.cathay.mod.effect.MirrorDimensionEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> ASTRAL_PROJECTION_EFFECT = MOB_EFFECTS.register("astral_projection", fr.cathay.mod.effect.AstralProjectionEffect::new);

    // Effets d'artefacts
    public static final DeferredHolder<MobEffect, MobEffect> CLOAK_FLIGHT_EFFECT = MOB_EFFECTS.register("cloak_flight", fr.cathay.mod.effect.CloakFlightEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> TIME_RESTORATION_EFFECT = MOB_EFFECTS.register("time_restoration", fr.cathay.mod.effect.TimeRestorationEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> PERSONAL_TIME_REWIND_EFFECT = MOB_EFFECTS.register("personal_time_rewind", fr.cathay.mod.effect.PersonalTimeRewindEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> TEMPORAL_MANIPULATION_EFFECT = MOB_EFFECTS.register("temporal_manipulation", fr.cathay.mod.effect.TemporalManipulationEffect::new);

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);

    public static final DeferredRegister<net.minecraft.world.entity.EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final DeferredRegister<net.minecraft.network.syncher.EntityDataSerializer<?>> ENTITY_DATA_SERIALIZERS = DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, MODID);

    public static final DeferredHolder<net.minecraft.network.syncher.EntityDataSerializer<?>, net.minecraft.network.syncher.EntityDataSerializer<net.minecraft.world.phys.Vec3>> VEC3_SERIALIZER = ENTITY_DATA_SERIALIZERS.register("vec3", 
            () -> net.minecraft.network.syncher.EntityDataSerializer.forValueType(net.minecraft.network.codec.ByteBufCodecs.fromCodec(net.minecraft.world.phys.Vec3.CODEC)));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SkillData>> SKILLS = ATTACHMENT_TYPES.register(
            "skills", () -> AttachmentType.builder(() -> SkillData.EMPTY).serialize(SkillData.CODEC).copyOnDeath().build()
    );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ManaData>> MANA = ATTACHMENT_TYPES.register(
            "mana", () -> AttachmentType.builder(() -> ManaData.DEFAULT).serialize(ManaData.CODEC).copyOnDeath().build()
    );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SkillTreeData>> SKILL_TREE = ATTACHMENT_TYPES.register(
            "skill_tree", () -> AttachmentType.builder(() -> SkillTreeData.DEFAULT).serialize(SkillTreeData.CODEC).copyOnDeath().build()
    );

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.FlyingSwordEntity>> FLYING_SWORD_ENTITY = ENTITY_TYPES.register("flying_sword",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.FlyingSwordEntity>of(fr.cathay.mod.entity.FlyingSwordEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).build("flying_sword"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.QiShotEntity>> QI_SHOT_ENTITY = ENTITY_TYPES.register("qi_shot",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.QiShotEntity>of(fr.cathay.mod.entity.QiShotEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).build("qi_shot"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.MetalSpikeEntity>> METAL_SPIKE_ENTITY = ENTITY_TYPES.register("metal_spike",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.MetalSpikeEntity>of(fr.cathay.mod.entity.MetalSpikeEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(10).build("metal_spike"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.FireballEntity>> FIREBALL_ENTITY = ENTITY_TYPES.register("fireball",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.FireballEntity>of(fr.cathay.mod.entity.FireballEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).build("fireball"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.LightningBoltEntity>> LIGHTNING_BOLT_ENTITY = ENTITY_TYPES.register("lightning_bolt",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.LightningBoltEntity>of(fr.cathay.mod.entity.LightningBoltEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(10).build("lightning_bolt"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.StormEntity>> STORM_ENTITY = ENTITY_TYPES.register("storm",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.StormEntity>of(fr.cathay.mod.entity.StormEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).build("storm"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.WitherGraspEntity>> WITHER_GRASP_ENTITY = ENTITY_TYPES.register("wither_grasp",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.WitherGraspEntity>of(fr.cathay.mod.entity.WitherGraspEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).build("wither_grasp"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.TornadoEntity>> TORNADO_ENTITY = ENTITY_TYPES.register("tornado",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.TornadoEntity>of(fr.cathay.mod.entity.TornadoEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(10).build("tornado"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.LightningChainEntity>> LIGHTNING_CHAIN_ENTITY = ENTITY_TYPES.register("lightning_chain",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.LightningChainEntity>of(fr.cathay.mod.entity.LightningChainEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(10).build("lightning_chain"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.CloneEntity>> CLONE_ENTITY = ENTITY_TYPES.register("clone",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.CloneEntity>of(fr.cathay.mod.entity.CloneEntity::new, net.minecraft.world.entity.MobCategory.CREATURE)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).build("clone"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.BoltsOfBalthakkEntity>> BOLTS_OF_BALTHAKK_ENTITY = ENTITY_TYPES.register("bolts_of_balthakk",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.BoltsOfBalthakkEntity>of(fr.cathay.mod.entity.BoltsOfBalthakkEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(10).build("bolts_of_balthakk"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.CrimsonBandsEntity>> CRIMSON_BANDS_ENTITY = ENTITY_TYPES.register("crimson_bands",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.CrimsonBandsEntity>of(fr.cathay.mod.entity.CrimsonBandsEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(10).build("crimson_bands"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.MirrorDimensionEntity>> MIRROR_DIMENSION_ENTITY = ENTITY_TYPES.register("mirror_dimension",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.MirrorDimensionEntity>of(fr.cathay.mod.entity.MirrorDimensionEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(128).updateInterval(2).build("mirror_dimension"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.TimeRestorationZoneEntity>> TIME_RESTORATION_ZONE_ENTITY = ENTITY_TYPES.register("time_restoration_zone",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.TimeRestorationZoneEntity>of(fr.cathay.mod.entity.TimeRestorationZoneEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(128).updateInterval(2).build("time_restoration_zone"));

    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<fr.cathay.mod.entity.AstralBodyEntity>> ASTRAL_BODY_ENTITY = ENTITY_TYPES.register("astral_body",
            () -> net.minecraft.world.entity.EntityType.Builder.<fr.cathay.mod.entity.AstralBodyEntity>of(fr.cathay.mod.entity.AstralBodyEntity::new, net.minecraft.world.entity.MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(64).updateInterval(3).build("astral_body"));

    public static final KeyMapping SKILL_MENU_KEY = new KeyMapping(
            "key.cathaymod.skill_menu",
            GLFW.GLFW_KEY_K,
            "key.categories.cathaymod"
    );

    public static final KeyMapping PROFILE_MENU_KEY = new KeyMapping(
            "key.cathaymod.profile_menu",
            GLFW.GLFW_KEY_P,
            "key.categories.cathaymod"
    );

    public static final KeyMapping SKILL_SLOT_1 = new KeyMapping(
            "key.cathaymod.skill_slot_1",
            GLFW.GLFW_KEY_V,
            "key.categories.cathaymod"
    );

    public static final KeyMapping SKILL_SLOT_2 = new KeyMapping(
            "key.cathaymod.skill_slot_2",
            GLFW.GLFW_KEY_B,
            "key.categories.cathaymod"
    );

    public static final KeyMapping MEDITATION_KEY = new KeyMapping(
            "key.cathaymod.meditation",
            GLFW.GLFW_KEY_M,
            "key.categories.cathaymod"
    );

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(BuiltInRegistries.MENU, MODID);

    public static final DeferredBlock<Block> ALCHEMY_FURNACE = BLOCKS.register("alchemy_furnace",
            () -> new AlchemyFurnaceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.5f).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> ALCHEMY_FURNACE_ITEM = ITEMS.registerSimpleBlockItem("alchemy_furnace", ALCHEMY_FURNACE);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlchemyFurnaceBlockEntity>> ALCHEMY_FURNACE_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.register("alchemy_furnace",
            () -> BlockEntityType.Builder.of(AlchemyFurnaceBlockEntity::new, ALCHEMY_FURNACE.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<AlchemyFurnaceMenu>> ALCHEMY_FURNACE_MENU = MENU_TYPES.register("alchemy_furnace",
            () -> IMenuTypeExtension.create(AlchemyFurnaceMenu::new));
    public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block", BlockBehaviour.Properties.of().mapColor(MapColor.STONE));
    // Creates a new BlockItem with the id "examplemod:example_block", combining the namespace and path
    public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);

    public static final DeferredBlock<Block> CATHAY_ORE = BLOCKS.registerSimpleBlock("cathay_ore", 
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0f, 3.0f).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> CATHAY_ORE_ITEM = ITEMS.registerSimpleBlockItem("cathay_ore", CATHAY_ORE);
    public static final DeferredItem<Item> ALCHEMY_RECIPE_BOOK = ITEMS.register("alchemy_recipe_book",
            () -> new AlchemyRecipeBookItem(new Item.Properties().stacksTo(1)));

    // Creates a new food item with the id "cathaymod:example_id", nutrition 1 and saturation 2
    public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", new Item.Properties().food(new FoodProperties.Builder()
            .alwaysEdible().nutrition(1).saturationModifier(2f).build()));

    public static final DeferredItem<Item> CATHAY_GEM = ITEMS.registerSimpleItem("cathay_gem", new Item.Properties());
    public static final DeferredItem<Item> CATHAY_INGOT = ITEMS.registerSimpleItem("cathay_ingot", new Item.Properties());
    public static final DeferredItem<Item> RAW_CATHAY = ITEMS.registerSimpleItem("raw_cathay", new Item.Properties());

    public static final DeferredItem<SwordItem> CATHAY_SWORD = ITEMS.register("cathay_sword",
            () -> new CathaySwordItem(Tiers.DIAMOND, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.4f))));

    public static final DeferredItem<JadeEmperorSpearItem> JADE_EMPEROR_SPEAR = ITEMS.register("jade_emperor_spear",
            () -> new JadeEmperorSpearItem(Tiers.DIAMOND, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 10, -2.4f))));

    public static final DeferredItem<CelestialDemonSwordItem> CELESTIAL_DEMON_SWORD = ITEMS.register("celestial_demon_sword",
            () -> new CelestialDemonSwordItem(Tiers.NETHERITE, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.NETHERITE, 3, -2.4f))));

    public static final DeferredItem<PlumBlossomSwordItem> PLUM_BLOSSOM_SWORD = ITEMS.register("plum_blossom_sword",
            () -> new PlumBlossomSwordItem(Tiers.IRON, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.IRON, 3, -2.4f))));

    public static final DeferredItem<PickaxeItem> CATHAY_PICKAXE = ITEMS.register("cathay_pickaxe",
            () -> new PickaxeItem(Tiers.DIAMOND, new Item.Properties().attributes(PickaxeItem.createAttributes(Tiers.DIAMOND, 1, -2.8f))));

    public static final DeferredItem<ArmorItem> CATHAY_HELMET = ITEMS.register("cathay_helmet",
            () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(33))));
    public static final DeferredItem<ArmorItem> CATHAY_CHESTPLATE = ITEMS.register("cathay_chestplate",
            () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(33))));
    public static final DeferredItem<ArmorItem> CATHAY_LEGGINGS = ITEMS.register("cathay_leggings",
            () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.LEGGINGS, new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(33))));
    // Artefacts
    public static final DeferredItem<fr.cathay.mod.item.CloakOfLevitationItem> CLOAK_OF_LEVITATION = ITEMS.register("cloak_of_levitation",
            () -> new fr.cathay.mod.item.CloakOfLevitationItem(new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(5))));

    public static final DeferredItem<fr.cathay.mod.item.EyeOfAgamottoItem> EYE_OF_AGAMOTTO = ITEMS.register("eye_of_agamotto",
            () -> new fr.cathay.mod.item.EyeOfAgamottoItem(new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(37))));

    public static final DeferredItem<ArmorItem> CATHAY_BOOTS = ITEMS.register("cathay_boots",
            () -> new ArmorItem(ArmorMaterials.DIAMOND, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(33))));

    public static final DeferredItem<SkillBookItem> STRENGTH_SKILL_BOOK = ITEMS.register("strength_skill_book",
            () -> new SkillBookItem(MobEffects.DAMAGE_BOOST, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> SPEED_SKILL_BOOK = ITEMS.register("speed_skill_book",
            () -> new SkillBookItem(MobEffects.MOVEMENT_SPEED, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> BLINK_STRIKE_SKILL_BOOK = ITEMS.register("blink_strike_skill_book",
            () -> new SkillBookItem(BLINK_STRIKE_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> MULTI_SWORD_STRIKE_SKILL_BOOK = ITEMS.register("multi_sword_strike_skill_book",
            () -> new SkillBookItem(MULTI_SWORD_STRIKE_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> MULTI_FIST_STRIKE_SKILL_BOOK = ITEMS.register("multi_fist_strike_skill_book",
            () -> new SkillBookItem(MULTI_FIST_STRIKE_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> QI_SHOT_SKILL_BOOK = ITEMS.register("qi_shot_skill_book",
            () -> new SkillBookItem(QI_SHOT_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> SWORD_REINFORCEMENT_SKILL_BOOK = ITEMS.register("sword_reinforcement_skill_book",
            () -> new SkillBookItem(SWORD_REINFORCEMENT_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> FIST_REINFORCEMENT_SKILL_BOOK = ITEMS.register("fist_reinforcement_skill_book",
            () -> new SkillBookItem(FIST_REINFORCEMENT_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> REINFORCEMENT_SKILL_BOOK = ITEMS.register("reinforcement_skill_book",
            () -> new SkillBookItem(REINFORCEMENT_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> COMBAT_FOCUS_SKILL_BOOK = ITEMS.register("combat_focus_skill_book",
            () -> new SkillBookItem(COMBAT_FOCUS_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> FLYING_SWORD_SKILL_BOOK = ITEMS.register("flying_sword_skill_book",
            () -> new SkillBookItem(FLYING_SWORD_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> LEAD_SKIN_SKILL_BOOK = ITEMS.register("lead_skin_skill_book",
            () -> new SkillBookItem(LEAD_SKIN_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> METAL_SPIKE_SKILL_BOOK = ITEMS.register("metal_spike_skill_book",
            () -> new SkillBookItem(METAL_SPIKE_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> RUST_SKILL_BOOK = ITEMS.register("rust_skill_book",
            () -> new SkillBookItem(RUST_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> GOLD_TRANSMUTATION_SKILL_BOOK = ITEMS.register("gold_transmutation_skill_book",
            () -> new SkillBookItem(GOLD_TRANSMUTATION_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> TRANSMUTATION_SKILL_BOOK = ITEMS.register("transmutation_skill_book",
            () -> new SkillBookItem(TRANSMUTATION_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> FIREBALL_SKILL_BOOK = ITEMS.register("fireball_skill_book",
            () -> new SkillBookItem(FIREBALL_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> CLOAK_OF_FLAMES_SKILL_BOOK = ITEMS.register("cloak_of_flames_skill_book",
            () -> new SkillBookItem(CLOAK_OF_FLAMES_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> DRAGON_BREATH_SKILL_BOOK = ITEMS.register("dragon_breath_skill_book",
            () -> new SkillBookItem(DRAGON_BREATH_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> ASH_WALKER_SKILL_BOOK = ITEMS.register("ash_walker_skill_book",
            () -> new SkillBookItem(ASH_WALKER_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> LIGHTNING_STRIKE_SKILL_BOOK = ITEMS.register("lightning_strike_skill_book",
            () -> new SkillBookItem(LIGHTNING_STRIKE_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> STORM_SKILL_BOOK = ITEMS.register("storm_skill_book",
            () -> new SkillBookItem(STORM_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> WITHER_GRASP_SKILL_BOOK = ITEMS.register("wither_grasp_skill_book",
            () -> new SkillBookItem(WITHER_GRASP_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> TORNADO_SKILL_BOOK = ITEMS.register("tornado_skill_book",
            () -> new SkillBookItem(TORNADO_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> LIGHTNING_CHAIN_SKILL_BOOK = ITEMS.register("lightning_chain_skill_book",
            () -> new SkillBookItem(LIGHTNING_CHAIN_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> CLONE_SKILL_BOOK = ITEMS.register("clone_skill_book",
            () -> new SkillBookItem(CLONE_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> BOLTS_OF_BALTHAKK_SKILL_BOOK = ITEMS.register("bolts_of_balthakk_skill_book",
            () -> new SkillBookItem(BOLTS_OF_BALTHAKK_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> CRIMSON_BANDS_SKILL_BOOK = ITEMS.register("crimson_bands_skill_book",
            () -> new SkillBookItem(CRIMSON_BANDS_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> MIRROR_DIMENSION_SKILL_BOOK = ITEMS.register("mirror_dimension_skill_book",
            () -> new SkillBookItem(MIRROR_DIMENSION_EFFECT, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<SkillBookItem> ASTRAL_PROJECTION_SKILL_BOOK = ITEMS.register("astral_projection_skill_book",
            () -> new SkillBookItem(ASTRAL_PROJECTION_EFFECT, new Item.Properties().stacksTo(1)));

    public static final DeferredItem<PillItem> MANA_PILL = ITEMS.register("mana_pill",
            () -> new PillItem(new Item.Properties(), "item.cathaymod.mana_pill.desc", PillItem::manaEffect));

    public static final DeferredItem<PillItem> CULTIVATION_PILL = ITEMS.register("cultivation_pill",
            () -> new PillItem(new Item.Properties(), "item.cathaymod.cultivation_pill.desc", PillItem::cultivationEffect));

    // Creates a creative tab with the id "cathaymod:example_tab" for the example item, that is placed after the combat tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cathaymod")) //The language key for the title of your CreativeModeTab
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> CATHAY_GEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXAMPLE_ITEM.get()); // Add the example item to the tab. For your own tabs, this method is preferred over the event
                output.accept(CATHAY_GEM.get());
                output.accept(CATHAY_INGOT.get());
                output.accept(RAW_CATHAY.get());
                output.accept(CATHAY_SWORD.get());
                output.accept(JADE_EMPEROR_SPEAR.get());
                output.accept(CELESTIAL_DEMON_SWORD.get());
                output.accept(PLUM_BLOSSOM_SWORD.get());
                output.accept(CATHAY_PICKAXE.get());
                output.accept(CATHAY_HELMET.get());
                output.accept(CATHAY_CHESTPLATE.get());
                output.accept(CATHAY_LEGGINGS.get());
                output.accept(CATHAY_BOOTS.get());
                output.accept(CLOAK_OF_LEVITATION.get());
                output.accept(EYE_OF_AGAMOTTO.get());
                output.accept(STRENGTH_SKILL_BOOK.get());
                output.accept(SPEED_SKILL_BOOK.get());
                output.accept(BLINK_STRIKE_SKILL_BOOK.get());
                output.accept(MULTI_SWORD_STRIKE_SKILL_BOOK.get());
                output.accept(MULTI_FIST_STRIKE_SKILL_BOOK.get());
                output.accept(QI_SHOT_SKILL_BOOK.get());
                output.accept(SWORD_REINFORCEMENT_SKILL_BOOK.get());
                output.accept(FIST_REINFORCEMENT_SKILL_BOOK.get());
                output.accept(REINFORCEMENT_SKILL_BOOK.get());
                output.accept(COMBAT_FOCUS_SKILL_BOOK.get());
                output.accept(FLYING_SWORD_SKILL_BOOK.get());
                output.accept(LEAD_SKIN_SKILL_BOOK.get());
                output.accept(METAL_SPIKE_SKILL_BOOK.get());
                output.accept(RUST_SKILL_BOOK.get());
                output.accept(GOLD_TRANSMUTATION_SKILL_BOOK.get());
                output.accept(TRANSMUTATION_SKILL_BOOK.get());
                output.accept(FIREBALL_SKILL_BOOK.get());
                output.accept(CLOAK_OF_FLAMES_SKILL_BOOK.get());
                output.accept(DRAGON_BREATH_SKILL_BOOK.get());
                output.accept(ASH_WALKER_SKILL_BOOK.get());
                output.accept(LIGHTNING_STRIKE_SKILL_BOOK.get());
                output.accept(STORM_SKILL_BOOK.get());
                output.accept(WITHER_GRASP_SKILL_BOOK.get());
                output.accept(TORNADO_SKILL_BOOK.get());
                output.accept(LIGHTNING_CHAIN_SKILL_BOOK.get());
                output.accept(CLONE_SKILL_BOOK.get());
                output.accept(BOLTS_OF_BALTHAKK_SKILL_BOOK.get());
                output.accept(CRIMSON_BANDS_SKILL_BOOK.get());
                output.accept(MIRROR_DIMENSION_SKILL_BOOK.get());
                output.accept(ASTRAL_PROJECTION_SKILL_BOOK.get());
                output.accept(MANA_PILL.get());
                output.accept(CULTIVATION_PILL.get());
                output.accept(ALCHEMY_FURNACE_ITEM.get());
                output.accept(ALCHEMY_RECIPE_BOOK.get());
                output.accept(CATHAY_ORE_ITEM.get());
                output.accept(EXAMPLE_BLOCK_ITEM.get());
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public CathayMod(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);
        
        MOB_EFFECTS.register(modEventBus);
        
        ATTACHMENT_TYPES.register(modEventBus);
        
        ENTITY_TYPES.register(modEventBus);
        
        ENTITY_DATA_SERIALIZERS.register(modEventBus);

        BLOCK_ENTITY_TYPES.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        
        modEventBus.addListener(this::registerPayloads);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (CathayMod) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void registerPayloads(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar(MODID).versioned("1.0");
        registrar.playToServer(ActivateSkillPacket.TYPE, ActivateSkillPacket.STREAM_CODEC, ActivateSkillPacket::handle);
        registrar.playToServer(BindSkillPacket.TYPE, BindSkillPacket.STREAM_CODEC, BindSkillPacket::handle);
        registrar.playToServer(UseBoundSkillPacket.TYPE, UseBoundSkillPacket.STREAM_CODEC, UseBoundSkillPacket::handle);
        registrar.playToServer(fr.cathay.mod.network.FlyingSwordAttackPacket.TYPE, fr.cathay.mod.network.FlyingSwordAttackPacket.STREAM_CODEC, fr.cathay.mod.network.FlyingSwordAttackPacket::handle);
        registrar.playToServer(fr.cathay.mod.network.MeditationPacket.TYPE, fr.cathay.mod.network.MeditationPacket.STREAM_CODEC, fr.cathay.mod.network.MeditationPacket::handle);
        registrar.playToServer(fr.cathay.mod.network.SkillChannelingPacket.TYPE, fr.cathay.mod.network.SkillChannelingPacket.STREAM_CODEC, fr.cathay.mod.network.SkillChannelingPacket::handle);
        registrar.playToServer(SyncCtrlStatePacket.TYPE, SyncCtrlStatePacket.STREAM_CODEC, SyncCtrlStatePacket::handle);
        registrar.playToClient(SyncSkillsPacket.TYPE, SyncSkillsPacket.STREAM_CODEC, SyncSkillsPacket::handle);
        registrar.playToClient(SyncManaPacket.TYPE, SyncManaPacket.STREAM_CODEC, SyncManaPacket::handle);
        
        // Nouveaux paquets pour l'arbre de compétences
        registrar.playToClient(fr.cathay.mod.network.SyncSkillTreePacket.TYPE, fr.cathay.mod.network.SyncSkillTreePacket.STREAM_CODEC, fr.cathay.mod.network.SyncSkillTreePacket::handle);
        registrar.playToServer(fr.cathay.mod.network.UnlockSkillNodePacket.TYPE, fr.cathay.mod.network.UnlockSkillNodePacket.STREAM_CODEC, fr.cathay.mod.network.UnlockSkillNodePacket::handle);

        // Packet pour les artefacts
        registrar.playToServer(fr.cathay.mod.network.ToggleArtifactPacket.TYPE, fr.cathay.mod.network.ToggleArtifactPacket.STREAM_CODEC, fr.cathay.mod.network.ToggleArtifactPacket::handle);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(EXAMPLE_BLOCK_ITEM);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            // Récupérer les données de l'ancien joueur (original)
            SkillData oldSkills = event.getOriginal().getData(SKILLS);
            // Les appliquer au nouveau joueur (entity)
            event.getEntity().setData(SKILLS, oldSkills);
            
            // Synchronisation avec le client après la réapparition
            if (event.getEntity() instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(oldSkills));
                PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(event.getEntity().getData(MANA)));
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            SkillData skills = serverPlayer.getData(SKILLS);
            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(skills));
            PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(serverPlayer.getData(MANA)));
            PacketDistributor.sendToPlayer(serverPlayer, new fr.cathay.mod.network.SyncSkillTreePacket(serverPlayer.getData(SKILL_TREE)));
            
            // Réappliquer les bonus des compétences débloquées
            fr.cathay.mod.network.UnlockSkillNodePacket.applyAllUnlockedStats(serverPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            SkillData skills = serverPlayer.getData(SKILLS);
            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(skills));
            PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(serverPlayer.getData(MANA)));
            PacketDistributor.sendToPlayer(serverPlayer, new fr.cathay.mod.network.SyncSkillTreePacket(serverPlayer.getData(SKILL_TREE)));
            
            // Réappliquer les bonus des compétences débloquées après réapparition
            fr.cathay.mod.network.UnlockSkillNodePacket.applyAllUnlockedStats(serverPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            SkillData skills = serverPlayer.getData(SKILLS);
            PacketDistributor.sendToPlayer(serverPlayer, new SyncSkillsPacket(skills));
            PacketDistributor.sendToPlayer(serverPlayer, new SyncManaPacket(serverPlayer.getData(MANA)));
            PacketDistributor.sendToPlayer(serverPlayer, new fr.cathay.mod.network.SyncSkillTreePacket(serverPlayer.getData(SKILL_TREE)));
        }
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        ManaCommand.register(event.getDispatcher());
        fr.cathay.mod.command.RaceCommand.register(event.getDispatcher());
        fr.cathay.mod.command.ClassCommand.register(event.getDispatcher());
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onAddReloadListeners(net.neoforged.neoforge.event.AddReloadListenerEvent event) {
        event.addListener(new net.minecraft.server.packs.resources.SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(net.minecraft.server.packs.resources.ResourceManager resourceManager, net.minecraft.util.profiling.ProfilerFiller profiler) {
                SkillTreeRegistry.loadTreesServer(resourceManager);
                return null;
            }

            @Override
            protected void apply(Void object, net.minecraft.server.packs.resources.ResourceManager resourceManager, net.minecraft.util.profiling.ProfilerFiller profiler) {
            }
        });
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.MOD)
    static class ModEvents {
        @SubscribeEvent
        static void onEntityAttributeCreation(net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) {
            event.put(CLONE_ENTITY.get(), fr.cathay.mod.entity.CloneEntity.createAttributes().build());
            event.put(ASTRAL_BODY_ENTITY.get(), fr.cathay.mod.entity.AstralBodyEntity.createAttributes().build());
        }
    }

    @EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static class ClientModEvents {
        @SubscribeEvent
        static void onClientSetup(FMLClientSetupEvent event) {
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }

        @SubscribeEvent
        static void registerEntityRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(FLYING_SWORD_ENTITY.get(), fr.cathay.mod.client.renderer.FlyingSwordRenderer::new);
            event.registerEntityRenderer(QI_SHOT_ENTITY.get(), fr.cathay.mod.client.renderer.QiShotRenderer::new);
            event.registerEntityRenderer(METAL_SPIKE_ENTITY.get(), fr.cathay.mod.client.renderer.MetalSpikeRenderer::new);
            event.registerEntityRenderer(FIREBALL_ENTITY.get(), fr.cathay.mod.client.renderer.FireballRenderer::new);
            event.registerEntityRenderer(LIGHTNING_BOLT_ENTITY.get(), fr.cathay.mod.client.renderer.LightningBoltRenderer::new);
            event.registerEntityRenderer(STORM_ENTITY.get(), fr.cathay.mod.client.renderer.StormRenderer::new);
            event.registerEntityRenderer(WITHER_GRASP_ENTITY.get(), fr.cathay.mod.client.renderer.WitherGraspRenderer::new);
            event.registerEntityRenderer(TORNADO_ENTITY.get(), fr.cathay.mod.client.renderer.TornadoRenderer::new);
            event.registerEntityRenderer(LIGHTNING_CHAIN_ENTITY.get(), fr.cathay.mod.client.renderer.LightningChainRenderer::new);
            event.registerEntityRenderer(CLONE_ENTITY.get(), fr.cathay.mod.client.renderer.CloneRenderer::new);
            event.registerEntityRenderer(BOLTS_OF_BALTHAKK_ENTITY.get(), fr.cathay.mod.client.renderer.BoltsOfBalthakkRenderer::new);
            event.registerEntityRenderer(CRIMSON_BANDS_ENTITY.get(), fr.cathay.mod.client.renderer.CrimsonBandsRenderer::new);
            event.registerEntityRenderer(MIRROR_DIMENSION_ENTITY.get(), fr.cathay.mod.client.renderer.MirrorDimensionRenderer::new);
            event.registerEntityRenderer(ASTRAL_BODY_ENTITY.get(), fr.cathay.mod.client.renderer.AstralBodyRenderer::new);
            event.registerEntityRenderer(TIME_RESTORATION_ZONE_ENTITY.get(), net.minecraft.client.renderer.entity.NoopRenderer::new);
        }

        @SubscribeEvent
        static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(SKILL_MENU_KEY);
            event.register(PROFILE_MENU_KEY);
            event.register(SKILL_SLOT_1);
            event.register(SKILL_SLOT_2);
            event.register(MEDITATION_KEY);
        }

        @SubscribeEvent
        public static void registerScreens(RegisterMenuScreensEvent event) {
            event.register(ALCHEMY_FURNACE_MENU.get(), AlchemyFurnaceScreen::new);
        }
    }

    @EventBusSubscriber(modid = CathayMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    static class ClientForgeEvents {
        private static boolean slot1Pressed = false;
        private static boolean slot2Pressed = false;

        @SubscribeEvent
        static void onClientTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
            if (event.getEntity().level().isClientSide && event.getEntity() == Minecraft.getInstance().player) {
                Player player = event.getEntity();
                boolean s1 = SKILL_SLOT_1.isDown();
                boolean s2 = SKILL_SLOT_2.isDown();

                if (s1 != slot1Pressed) {
                    slot1Pressed = s1;
                    handleChanneling(player, 1, s1);
                }
                if (s2 != slot2Pressed) {
                    slot2Pressed = s2;
                    handleChanneling(player, 2, s2);
                }
            }
        }

        private static void handleChanneling(Player player, int slot, boolean pressed) {
            SkillData skillData = player.getData(SKILLS);
            ResourceLocation skillId = skillData.bindings().get(slot);
            if (skillId != null && skillId.equals(METAL_SPIKE_EFFECT.getId())) {
                if (pressed) {
                    // Vérifier si on peut lancer (cooldown, mana)
                    // On laisse le UseBoundSkillPacket gérer le début s'il n'y a pas de cooldown
                    // Mais on a besoin de savoir quand on arrête
                } else {
                    // Arrêter la canalisation si c'était celle du métal
                    if (skillData.channelingSkill().isPresent() && skillData.channelingSkill().get().equals(skillId)) {
                        PacketDistributor.sendToServer(new fr.cathay.mod.network.SkillChannelingPacket(java.util.Optional.empty()));
                    }
                }
            }
        }

        @SubscribeEvent
        static void onKeyInput(InputEvent.Key event) {
            if (SKILL_MENU_KEY.consumeClick()) {
                Minecraft.getInstance().setScreen(new SkillScreen(Minecraft.getInstance().player));
            }
            if (PROFILE_MENU_KEY.consumeClick()) {
                Minecraft.getInstance().setScreen(new fr.cathay.mod.client.screen.MainMenuScreen(Minecraft.getInstance().player));
            }
            if (SKILL_SLOT_1.consumeClick()) {
                PacketDistributor.sendToServer(new UseBoundSkillPacket(1));
            }
            if (SKILL_SLOT_2.consumeClick()) {
                PacketDistributor.sendToServer(new UseBoundSkillPacket(2));
            }
            if (MEDITATION_KEY.consumeClick()) {
                PacketDistributor.sendToServer(new fr.cathay.mod.network.MeditationPacket());
            }
        }

        @SubscribeEvent
        static void onMouseInput(InputEvent.MouseButton.Pre event) {
            if (event.getButton() == GLFW.GLFW_MOUSE_BUTTON_LEFT && event.getAction() == GLFW.GLFW_PRESS) {
                Player player = Minecraft.getInstance().player;
                if (player != null && player.getData(SKILLS).isFlyingSwordActive()) {
                    PacketDistributor.sendToServer(new fr.cathay.mod.network.FlyingSwordAttackPacket());
                    event.setCanceled(true);
                }
            }
        }
    }
}
