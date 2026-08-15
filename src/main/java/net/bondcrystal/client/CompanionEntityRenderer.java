package net.bondcrystal.client;

import net.bondcrystal.entity.CompanionEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class CompanionEntityRenderer extends MobEntityRenderer<CompanionEntity, CompanionEntityModel> {

    private static final Identifier TEXTURE = Identifier.of("bondcrystal", "textures/entity/companion.png");

    public CompanionEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new CompanionEntityModel(context.getPart(CompanionEntityModel.LAYER)), 0.4f);
    }

    @Override
    public Identifier getTexture(CompanionEntity entity) {
        return TEXTURE;
    }
}
