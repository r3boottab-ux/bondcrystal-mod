package net.bondcrystal.client;

import net.bondcrystal.entity.CompanionEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** A small floating crystal cube - deliberately simple so it needs no external art beyond a texture. */
public class CompanionEntityModel extends SinglePartEntityModel<CompanionEntity> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(Identifier.of("bondcrystal", "companion"), "main");

    private final ModelPart crystal;

    public CompanionEntityModel(ModelPart root) {
        this.crystal = root.getChild("crystal");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();
        root.addChild("crystal",
                ModelPartBuilder.create().uv(0, 0).cuboid(-4.0f, -4.0f, -4.0f, 8.0f, 8.0f, 8.0f),
                ModelTransform.pivot(0.0f, 18.0f, 0.0f));
        return TexturedModelData.of(modelData, 64, 32);
    }

    @Override
    public ModelPart getPart() {
        return this.crystal;
    }

    @Override
    public void setAngles(CompanionEntity entity, float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch) {
        this.crystal.yaw = headYaw * MathHelper.RADIANS_PER_DEGREE;
        this.crystal.pitch = headPitch * MathHelper.RADIANS_PER_DEGREE;
        // gentle bob so it reads as "floating"
        this.crystal.pivotY = 18.0f + MathHelper.sin(animationProgress * 0.1f) * 1.5f;
    }
}
