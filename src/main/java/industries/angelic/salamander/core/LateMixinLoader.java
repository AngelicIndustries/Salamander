package industries.angelic.salamander.core;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import net.minecraft.launchwrapper.Launch;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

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
            if (efrModelHas("ModelFox", "torso")) mixins.add("etfuturum.MixinModelFoxCem");
            mixins.add("etfuturum.MixinFoxRendererCem");
            mixins.add("etfuturum.MixinModelElytraCem");
            mixins.add("etfuturum.MixinBrownMooshroomRendererCem");
            mixins.add("etfuturum.MixinEntityFoxCemInputs");
            mixins.add("etfuturum.MixinEntityBeeCemInputs");
            mixins.add("etfuturum.MixinModelBeeCem");
            if (efrModelHas("ModelRabbit", "rabbitBody")) mixins.add("etfuturum.MixinModelRabbitCem");
            if (efrModelHas("ModelEndermite", "bodyParts")) mixins.add("etfuturum.MixinModelEndermiteCem");
            mixins.add("etfuturum.MixinModelShulkerCem");
            if (efrModelHas("ModelShulkerBullet", "renderer")) mixins.add("etfuturum.MixinModelShulkerBulletCem");
            if (efrModelHas("ModelArmorStand", "standBase")) mixins.add("etfuturum.MixinModelArmorStandCem");
            if (efrModelHas("ModelNewBoat", "boatSides")) mixins.add("etfuturum.MixinModelNewBoatCem");
            mixins.add("etfuturum.MixinChestBoatRendererCem");
            if (efrModelHas("ModelBanner", "bannerSlate")) mixins.add("etfuturum.MixinModelBannerCem");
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

    /** Newer GTNH builds of Et Futurum rewrote some models with other parts. Those keep their native look. */
    private static boolean efrModelHas(String model, String field) {
        try {
            byte[] bytes = Launch.classLoader.getClassBytes("ganymedes01.etfuturum.client.model." + model);
            if (bytes == null) return false;
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE);
            return node.fields.stream()
                .anyMatch(f -> f.name.equals(field));
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean hasClass(String path) {
        return Launch.classLoader.getResource(path) != null;
    }
}
