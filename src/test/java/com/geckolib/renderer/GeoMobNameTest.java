package com.geckolib.renderer;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

public class GeoMobNameTest {

    @Test
    public void onlyNamedMobsUnderTheCrosshairOrExplicitlyVisibleNamesAreShown() {
        EntityZombie mob = new EntityZombie(null);
        assertFalse(GeoEntityRenderer.isMobNameVisible(mob, null));
        assertFalse(GeoEntityRenderer.isMobNameVisible(mob, mob));
        mob.setCustomNameTag("Fin");
        assertFalse(GeoEntityRenderer.isMobNameVisible(mob, new EntityZombie(null)));
        assertTrue(GeoEntityRenderer.isMobNameVisible(mob, mob));
        mob.setAlwaysRenderNameTag(true);
        assertTrue(GeoEntityRenderer.isMobNameVisible(mob, null));
    }
}
