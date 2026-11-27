package com.murmur;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;

public class MurmurRenderer extends MobRenderer<MurmurEntity, MurmurModel> {
    private static final ResourceLocation NORMAL = new ResourceLocation(MurmurMod.MODID, "textures/entity/murmur.png");
    private static final ResourceLocation HOLLOW = new ResourceLocation(MurmurMod.MODID, "textures/entity/murmur_hollow.png");

    public MurmurRenderer(EntityRendererManager manager) {
        super(manager, new MurmurModel(), 0.0F);
    }

    @Override
    public ResourceLocation getEntityTexture(MurmurEntity e) {
        return e.getStage() >= 2 ? HOLLOW : NORMAL;
    }

    @Override
    protected void preRenderCallback(MurmurEntity e, MatrixStack ms, float partialTicks) {
        if (e.getStage() >= 2) ms.scale(1.5F, 1.5F, 1.5F);
    }

    @Override
    protected int getBlockLight(MurmurEntity e, BlockPos pos) {
        return e.getStage() >= 2 ? 6 : 15; // brilla en la oscuridad
    }
}
