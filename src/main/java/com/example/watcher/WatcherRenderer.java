package com.example.watcher;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class WatcherRenderer extends MobRenderer<WatcherEntity, WatcherModel> {

    private static final ResourceLocation TEXTURE =
            new ResourceLocation(Watcher.MODID, "textures/entity/watcher.png");

    public WatcherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WatcherModel(ctx.bakeLayer(WatcherModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(WatcherEntity entity) {
        return TEXTURE;
    }
}
