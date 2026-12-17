package eldoria;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;
import org.bukkit.util.noise.SimplexOctaveGenerator;

/** Rolling valleys, lakes and tall snowy mountain ranges. */
public class Terrain extends ChunkGenerator {
    @Override
    public void generateNoise(WorldInfo world, Random random, int cx, int cz, ChunkData data) {
        SimplexOctaveGenerator hills = new SimplexOctaveGenerator(world.getSeed(), 5);
        SimplexOctaveGenerator ranges = new SimplexOctaveGenerator(world.getSeed() + 1, 3);
        hills.setScale(0.006);
        ranges.setScale(0.0025);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int wx = cx * 16 + x, wz = cz * 16 + z;
                double m = Math.max(0, ranges.noise(wx, wz, 0.5, 0.5, true));
                int h = (int) (68 + hills.noise(wx, wz, 0.5, 0.5, true) * 22 + m * m * 150);
                data.setBlock(x, world.getMinHeight(), z, Material.BEDROCK);
                for (int y = world.getMinHeight() + 1; y <= h; y++) {
                    Material block = Material.STONE;
                    if (y == h) block = h > 130 ? Material.SNOW_BLOCK : h > 105 ? Material.STONE : h <= 63 ? Material.SAND : Material.GRASS_BLOCK;
                    else if (y > h - 4 && h <= 105) block = h <= 63 ? Material.SAND : Material.DIRT;
                    data.setBlock(x, y, z, block);
                }
                for (int y = h + 1; y <= 62; y++) data.setBlock(x, y, z, Material.WATER);
            }
        }
    }

    @Override public boolean shouldGenerateCaves() { return true; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }
    @Override public boolean shouldGenerateStructures() { return true; }
}
