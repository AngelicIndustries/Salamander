package industries.angelic.salamander.mixins.late.aether;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import industries.angelic.salamander.skin.model.ModelPlayer;

/**
 * The accessories the Aether draws after the player, from its own vanilla model. Its own bugs are fixed in
 * {@link MixinPlayerAetherRendererFixes}.
 */
@Pseudo
@Mixin(targets = "com.gildedgames.the_aether.client.renders.entity.PlayerAetherRenderer", remap = false)
public abstract class MixinPlayerAetherRenderer {

    @Shadow
    @Final
    public ModelBiped modelMisc;

    /**
     * Gloves and the shield are drawn on the arms of the Aether's vanilla model: they hang where this player's arms do,
     * slim arms lower.
     */
    @Inject(method = "renderGloves", at = @At("HEAD"), require = 1)
    private void salamander$glovesOnTheArms(ItemStack gloves, EntityPlayer player, float scale, CallbackInfo ci) {
        Render render = RenderManager.instance.getEntityRenderObject(player);
        if (!(render instanceof RenderPlayer renderer) || !(renderer.modelBipedMain instanceof ModelPlayer model)) {
            return;
        }
        salamander$pivot(model.bipedRightArm, this.modelMisc.bipedRightArm);
        salamander$pivot(model.bipedLeftArm, this.modelMisc.bipedLeftArm);
    }

    @Unique
    private static void salamander$pivot(ModelRenderer from, ModelRenderer to) {
        to.setRotationPoint(from.rotationPointX, from.rotationPointY, from.rotationPointZ);
    }
}
