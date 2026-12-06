package industries.angelic.salamander.api.entity;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Eases the head turns the server sends for the entities a mod names, over three ticks as modern Minecraft does, where
 * 1.7.10 snaps a head to each. Salamander already eases the heads of living entities it draws with resource-pack
 * models. Register on the client during initialization.
 */
@SideOnly(Side.CLIENT)
public final class HeadTurns {

    private static final List<Predicate<? super Entity>> EASED = new CopyOnWriteArrayList<>();

    private HeadTurns() {}

    /** Eases the heads of the living entities this accepts. */
    public static void ease(Predicate<? super Entity> which) {
        EASED.add(Objects.requireNonNull(which, "which"));
    }

    /** Whether a mod asked for this entity's head to be eased. */
    public static boolean eased(Entity entity) {
        for (Predicate<? super Entity> which : EASED) if (which.test(entity)) return true;
        return false;
    }
}
