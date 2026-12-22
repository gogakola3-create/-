package com.example.watcher;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Watcher.MODID)
public class Watcher {
    public static final String MODID = "watcher";

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);

    public static final RegistryObject<EntityType<WatcherEntity>> WATCHER =
            ENTITIES.register("watcher", () -> EntityType.Builder
                    .of(WatcherEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 2.0F)
                    .fireImmune()
                    .build("watcher"));

    public Watcher() {
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        WatcherCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!(player.level() instanceof ServerLevel level)) return;
        if (level.getGameTime() % 100 != 0) return;

        long dayTime = level.getDayTime() % 24000L;
        if (dayTime < 13000L) return;
        if (level.random.nextFloat() > 0.35F) return;

        AABB area = player.getBoundingBox().inflate(64);
        if (!level.getEntitiesOfClass(WatcherEntity.class, area).isEmpty()) return;

        int dx = level.random.nextInt(29) - 14;
        int dz = level.random.nextInt(29) - 14;
        if (Math.abs(dx) < 10 && Math.abs(dz) < 10) return;

        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING,
                player.blockPosition().offset(dx, 0, dz));

        if (level.getMaxLocalRawBrightness(pos) > 3) return;

        WatcherEntity watcher = WATCHER.get().create(level);
        if (watcher == null) return;
        watcher.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5,
                level.random.nextFloat() * 360F, 0F);
        level.addFreshEntity(watcher);
    }
}
