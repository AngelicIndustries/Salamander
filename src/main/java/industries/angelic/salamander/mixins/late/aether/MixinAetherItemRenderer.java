package industries.angelic.salamander.mixins.late.aether;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import industries.angelic.salamander.api.skin.DrawKind;
import industries.angelic.salamander.api.skin.LayerDraw;
import industries.angelic.salamander.api.skin.SkinLayers;
import industries.angelic.salamander.skin.layers.LayerDraws;

@Pseudo
@Mixin(targets = "com.gildedgames.the_aether.client.renders.AetherItemRenderer", remap = false)
public abstract class MixinAetherItemRenderer {

    /** Over the flat sleeve, as the gloves are in the world. */
    @Unique
    private final ModelBiped salamander$legacyGloveModel = salamander$legacyGloveModel();

    /** The glove's arm, with its box at the origin, to be placed over the player's arm. */
    @Unique
    private static ModelBiped salamander$legacyGloveModel() {
        ModelBiped model = new ModelBiped(0.4F);
        model.bipedRightArm.setRotationPoint(0.0F, 0.0F, 0.0F);
        return model;
    }

    @Redirect(
        method = "renderFirstPersonArm",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/RenderPlayer;renderFirstPersonArm(Lnet/minecraft/entity/player/EntityPlayer;)V",
            ordinal = 1,
            remap = true),
        require = 1,
        remap = false)
    private void salamander$renderGlovedArm(RenderPlayer renderer, EntityPlayer player) {
        if (!(player instanceof AbstractClientPlayer client)) {
            renderer.renderFirstPersonArm(player);
            return;
        }
        // The arm's own sleeve draw opens inside this one and leaves out what the glove covers.
        try (LayerDraw draw = SkinLayers.begin(client, DrawKind.FIRST_PERSON, 0.0625F)) {
            LayerDraws.gloved(draw);
            renderer.renderFirstPersonArm(player);
        }
    }

    @Redirect(
        method = "renderFirstPersonArm",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/ModelRenderer;render(F)V", remap = true),
        require = 1,
        remap = false)
    private void salamander$renderLegacyGloveArm(ModelRenderer playerArm, float scale) {
        GL11.glPushMatrix();
        GL11.glTranslatef(playerArm.offsetX, playerArm.offsetY, playerArm.offsetZ);
        playerArm.postRender(scale);
        if (!playerArm.cubeList.isEmpty()) {
            // Fitted to the arm's box, which is three pixels wide on slim skins, so it covers what the sleeve leaves
            // out.
            ModelBox box = (ModelBox) playerArm.cubeList.get(0);
            GL11.glTranslatef(box.posX1 * scale, box.posY1 * scale, box.posZ1 * scale);
            GL11.glScalef(
                (box.posX2 - box.posX1) / 4.0F,
                (box.posY2 - box.posY1) / 12.0F,
                (box.posZ2 - box.posZ1) / 4.0F);
            GL11.glTranslatef(3.0F * scale, 2.0F * scale, 2.0F * scale);
        }
        GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
        GL11.glPolygonOffset(-1.0F, -10.0F);
        try {
            this.salamander$legacyGloveModel.bipedRightArm.render(scale);
        } finally {
            GL11.glPolygonOffset(0.0F, 0.0F);
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPopMatrix();
        }
    }
}
