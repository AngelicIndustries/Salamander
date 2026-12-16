package industries.angelic.salamander.core;

import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import industries.angelic.salamander.Salamander;
import industries.angelic.salamander.compat.ears.EarsTransformerAccess;

@SuppressWarnings("unused")
@LateMixin
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + Salamander.MODID + ".late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        java.util.List<String> mixins = new java.util.ArrayList<>();
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient() && industries.angelic.salamander.config.CemConfig.hooks && loadedMods.contains("etfuturum")) {
            mixins.add("etfuturum.MixinModelFoxCem");
            mixins.add("etfuturum.MixinFoxRendererCem");
            mixins.add("etfuturum.MixinModelElytraCem");
            mixins.add("etfuturum.MixinBrownMooshroomRendererCem");
            mixins.add("etfuturum.MixinEntityFoxCemInputs");
            mixins.add("etfuturum.MixinEntityBeeCemInputs");
            mixins.add("etfuturum.MixinModelBeeCem");
            mixins.add("etfuturum.MixinModelRabbitCem");
            mixins.add("etfuturum.MixinModelEndermiteCem");
            mixins.add("etfuturum.MixinModelShulkerCem");
            mixins.add("etfuturum.MixinModelShulkerBulletCem");
            mixins.add("etfuturum.MixinModelArmorStandCem");
            mixins.add("etfuturum.MixinModelNewBoatCem");
            mixins.add("etfuturum.MixinChestBoatRendererCem");
            mixins.add("etfuturum.MixinModelBannerCem");
            mixins.add("etfuturum.MixinModelHeadCem");
        }
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient() && industries.angelic.salamander.config.CemConfig.hooks && loadedMods.contains("angelica"))
            mixins.add("angelica.MixinVanillaModelMeshesCem");
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient() && loadedMods.contains("armoredarms")) {
            mixins.add("armoredarms.MixinArmModelRendererPlayerCem");
            mixins.add("armoredarms.MixinArmModelRendererPlayerSleeve");
        }
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) {
            // Player skins on other mods' renderers.
            EarsTransformerAccess.open();
            if (loadedMods.contains("etfuturum")) {
                mixins.add("etfuturum.MixinTileEntityFancySkullRenderer");
                // The elytra on bodies other mods bend (BodyFrames).
                mixins.add("etfuturum.MixinLayerBetterElytraBody");
                mixins.add("etfuturum.MixinModelElytraBody");
            }
            if (loadedMods.contains("aether_legacy")) {
                // Aether forks that draw gloves from a RenderPlayer mixin have no AetherItemRenderer.
                if (hasClass("com/gildedgames/the_aether/client/renders/AetherItemRenderer.class"))
                    mixins.add("aether.MixinAetherItemRenderer");
                mixins.add("aether.MixinPlayerAetherRenderer");
                if (!aetherFixesItself()) mixins.add("aether.MixinPlayerAetherRendererFixes");
            }
            if (loadedMods.contains("ears") || loadedMods.contains("foamfix"))
                mixins.add("ears.MixinLayerEarsDelegate");
            if (loadedMods.contains("Botania")) mixins.add("botania.MixinClientProxyPlayerModel");
            if (loadedMods.contains("Avaritia")) mixins.add("avaritia.MixinModelArmorInfinity");
            if (loadedMods.contains("modelcitizens")) mixins.add("modelcitizens.MixinRenderCorpse");
            if (loadedMods.contains("SmartRender")) mixins.add("smartrender.MixinSmartRenderModelPlayer");
        }
        return mixins;
    }

    /**
     * Whether the Aether fixes its accessory drawing bugs itself, as the Angelic Industries fork of Aether Legacy
     * Departure does. Looks its list of fixes up as a file, so no Aether class loads before the mixins apply.
     */
    private static boolean aetherFixesItself() {
        return hasClass("com/gildedgames/the_aether/api/AetherFixes.class");
    }

    private static boolean hasClass(String path) {
        return net.minecraft.launchwrapper.Launch.classLoader.getResource(path) != null;
    }
}
