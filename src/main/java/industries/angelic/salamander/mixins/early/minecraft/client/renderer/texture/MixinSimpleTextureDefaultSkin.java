package industries.angelic.salamander.mixins.early.minecraft.client.renderer.texture;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import industries.angelic.salamander.compat.ears.EarsDetect;
import industries.angelic.salamander.compat.wawelauth.WawelAuthCompat;
import industries.angelic.salamander.skin.source.ModernSkinImage;

/**
 * Vanilla's default skin is 64x32, while Salamander's player model and player heads take the 64x64 layout, so the arm
 * and parts of the body read transparent texels. The default skin is parsed as downloaded skins are, on the same
 * terms: Wawel Auth and Ears handle skins themselves.
 */
@Mixin(SimpleTexture.class)
public abstract class MixinSimpleTextureDefaultSkin {

    @Shadow
    @Final
    protected ResourceLocation textureLocation;

    @WrapOperation(
        method = "loadTexture",
        at = @At(
            value = "INVOKE",
            target = "Ljavax/imageio/ImageIO;read(Ljava/io/InputStream;)Ljava/awt/image/BufferedImage;",
            remap = false))
    private BufferedImage salamander$modernDefaultSkin(InputStream input, Operation<BufferedImage> original) {
        BufferedImage image = original.call(input);
        if (!AbstractClientPlayer.locationStevePng.equals(textureLocation) || WawelAuthCompat.isLoaded()
            || EarsDetect.isRendererActive()) return image;
        return ModernSkinImage.parse(image);
    }
}
