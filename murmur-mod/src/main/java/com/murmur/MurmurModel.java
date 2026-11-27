package com.murmur;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.model.ModelRenderer;

public class MurmurModel extends EntityModel<MurmurEntity> {
    private final ModelRenderer body;
    private final ModelRenderer eye;

    public MurmurModel() {
        this.textureWidth = 32;
        this.textureHeight = 32;

        body = new ModelRenderer(this, 0, 0);
        body.setRotationPoint(0.0F, 18.4F, 0.0F);
        body.addBox(-4.0F, -4.0F, -4.0F, 8, 8, 8);

        eye = new ModelRenderer(this, 0, 16);
        eye.setRotationPoint(0.0F, 0.0F, 0.0F);
        eye.addBox(-1.5F, -1.5F, -4.6F, 3, 3, 1);
        body.addChild(eye);
    }

    @Override
    public void setRotationAngles(MurmurEntity e, float limbSwing, float limbSwingAmount,
                                  float ageInTicks, float netHeadYaw, float headPitch) {
        body.rotateAngleY = netHeadYaw * ((float) Math.PI / 180F);
        body.rotateAngleX = headPitch * ((float) Math.PI / 180F);
        body.rotationPointY = 18.4F + (float) Math.sin(ageInTicks * 0.1F) * 0.6F;
    }

    @Override
    public void render(MatrixStack ms, IVertexBuilder vb, int light, int overlay,
                       float r, float g, float b, float a) {
        body.render(ms, vb, light, overlay, r, g, b, a);
    }
}
