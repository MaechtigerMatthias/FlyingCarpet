package me.sothatsit.flyingcarpet;

import me.sothatsit.flyingcarpet.model.BlockOffset;
import me.sothatsit.flyingcarpet.model.Region;
import org.bukkit.Art;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Painting;
import org.bukkit.util.BoundingBox;

import java.util.ArrayList;
import java.util.List;

final class HangingProtection {

    private static final boolean HAS_BOUNDING_BOX_API = hasBoundingBoxApi();

    private HangingProtection() {
    }

    private static boolean hasBoundingBoxApi() {
        try {
            Entity.class.getMethod("getBoundingBox");
            return true;
        } catch (NoSuchMethodException ignored) {
            return false;
        }
    }

    static boolean protects(Entity entity) {
        return entity instanceof ItemFrame || entity instanceof Painting;
    }

    static List<Region> nearbyRegions(World world, BlockOffset min, BlockOffset max) {
        List<Region> regions = new ArrayList<>();
        // An entity attached to a candidate block can be a block outside the carpet.
        Location center = new Location(world, (min.x + max.x + 1.0) / 2,
                (min.y + max.y + 1.0) / 2, (min.z + max.z + 1.0) / 2);
        for (Entity entity : world.getNearbyEntities(center, (max.x - min.x + 3.0) / 2,
                (max.y - min.y + 3.0) / 2, (max.z - min.z + 3.0) / 2)) {
            if (protects(entity)) {
                regions.add(protectedRegion((Hanging) entity));
            }
        }
        return regions;
    }

    static Region protectedRegion(Hanging entity) {
        if (HAS_BOUNDING_BOX_API) {
            BoundingBox box = entity.getBoundingBox().expand(entity.getAttachedFace(), 1);
            return coveringBlocks(box.getMinX(), box.getMinY(), box.getMinZ(),
                    box.getMaxX(), box.getMaxY(), box.getMaxZ());
        }

        return legacyProtectedRegion(entity);
    }

    private static Region legacyProtectedRegion(Hanging entity) {
        // Bukkit 1.13 and 1.13.1 predate Entity#getBoundingBox.
        Location center = entity.getLocation();
        BlockFace support = entity.getAttachedFace();
        double x = center.getBlockX() + 0.5;
        double y = center.getBlockY() + 0.5;
        double z = center.getBlockZ() + 0.5;
        double halfX = 0.5;
        double halfY = 0.5;
        double halfZ = 0.5;
        if (entity instanceof Painting) {
            Art art = ((Painting) entity).getArt();
            y = center.getY();
            halfY = art.getBlockHeight() / 2.0;
            if (support.getModX() == 0) {
                x = center.getX();
                halfX = art.getBlockWidth() / 2.0;
            }
            if (support.getModZ() == 0) {
                z = center.getZ();
                halfZ = art.getBlockWidth() / 2.0;
            }
        }

        return coveringBlocks(
                x - halfX + Math.min(0, support.getModX()),
                y - halfY + Math.min(0, support.getModY()),
                z - halfZ + Math.min(0, support.getModZ()),
                x + halfX + Math.max(0, support.getModX()),
                y + halfY + Math.max(0, support.getModY()),
                z + halfZ + Math.max(0, support.getModZ()));
    }

    private static Region coveringBlocks(double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        return new Region(new BlockOffset(Location.locToBlock(minX), Location.locToBlock(minY),
                Location.locToBlock(minZ)), new BlockOffset((int) Math.ceil(maxX) - 1,
                (int) Math.ceil(maxY) - 1, (int) Math.ceil(maxZ) - 1));
    }
}
