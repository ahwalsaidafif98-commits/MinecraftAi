package id.perang;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    private static final ResourceKey<EntityType<?>> KEY =
        ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("perang", "bot"));

    public static final EntityType<BotEntity> BOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, KEY,
        EntityType.Builder.<BotEntity>of(BotEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).build(KEY));

    static void register() {
        FabricDefaultAttributeRegistry.register(BOT, BotEntity.attributes());
    }
}
