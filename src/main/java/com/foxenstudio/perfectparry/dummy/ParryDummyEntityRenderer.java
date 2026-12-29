package com.foxenstudio.perfectparry.dummy;

import com.foxenstudio.perfectparry.PerfectParryMod;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.Identifier;

/** Renders the Perfect Parry testing dummy using the default Steve model. */
public class ParryDummyEntityRenderer extends BipedEntityRenderer<ParryDummyEntity, PlayerEntityModel<ParryDummyEntity>> {

    private static final Identifier STEVE_TEXTURE =
            Identifier.of("minecraft", "textures/entity/player/wide/steve.png");

    public ParryDummyEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new PlayerEntityModel<>(context.getPart(EntityModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public Identifier getTexture(ParryDummyEntity entity) {
        return STEVE_TEXTURE;
    }
}
