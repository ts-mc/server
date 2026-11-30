package com.theysix.tsxmas;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;

/** Staff-authored spawn centers. Does not spawn mobs or load chunks. */
final class DungeonSpawns {
    static final int MAX_POINTS = 70;
    private final Path file;
    DungeonSpawns(Path directory) { file = directory.resolve("dungeon-spawns.yml"); }

    static int id(String input) {
        if (!input.matches("[1-9][0-9]?")) throw new IllegalArgumentException("Spawn ID must be 1–70.");
        int id = Integer.parseInt(input);
        if (id > MAX_POINTS) throw new IllegalArgumentException("Spawn ID must be 1–70.");
        return id;
    }
    static void validateRadius(int radius) {
        if (radius < 0 || radius > 3) throw new IllegalArgumentException("Radius must be 0–3 blocks.");
    }
    record Point(String world, double x, double y, double z, float yaw) {
        Point {
            if (world == null || world.isBlank() || !Double.isFinite(x) || !Double.isFinite(y)
                    || !Double.isFinite(z) || !Float.isFinite(yaw)
                    || Math.abs(x) > 29_999_980 || Math.abs(z) > 29_999_980 || Math.abs(y) > 2048)
                throw new IllegalArgumentException("Invalid dungeon spawn coordinates.");
        }
    }
    record Data(int radius, SortedMap<Integer, Point> points) {
        Data { validateRadius(radius); points = Collections.unmodifiableSortedMap(new TreeMap<>(points)); }
    }
    Data load() throws Exception {
        if (!Files.exists(file)) return new Data(3, new TreeMap<>());
        var y = new YamlConfiguration(); y.load(file.toFile());
        if (y.getInt("schema-version") != 1 || !y.isInt("radius"))
            throw new IllegalArgumentException("Invalid dungeon-spawns.yml schema/radius.");
        var points = new TreeMap<Integer, Point>();
        var section = y.getConfigurationSection("points");
        if (section == null) throw new IllegalArgumentException("Missing dungeon spawn points section.");
        for (String key : section.getKeys(false)) {
            int n = id(key); String path = "points." + key + ".";
            for (String axis : List.of("x", "y", "z", "yaw"))
                if (!(y.get(path + axis) instanceof Number)) throw new IllegalArgumentException("Invalid spawn " + key + " " + axis);
            points.put(n, new Point(y.getString(path + "world"), y.getDouble(path + "x"),
                    y.getDouble(path + "y"), y.getDouble(path + "z"), (float)y.getDouble(path + "yaw")));
        }
        return new Data(y.getInt("radius"), points);
    }
    void save(Data data) throws IOException {
        var y = new YamlConfiguration(); y.set("schema-version", 1); y.set("radius", data.radius());
        y.createSection("points");
        for (var entry : data.points().entrySet()) {
            id(entry.getKey().toString());
            String key = "points." + entry.getKey() + "."; Point p = entry.getValue();
            y.set(key + "world", p.world()); y.set(key + "x", p.x()); y.set(key + "y", p.y());
            y.set(key + "z", p.z()); y.set(key + "yaw", p.yaw());
        }
        Path temp = Files.createTempFile(file.getParent(), "dungeon-spawns-", ".tmp");
        try {
            y.save(temp.toFile());
            // Fail rather than risk a partially written config on unsupported filesystems.
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }
    void put(int n, Point point) throws Exception {
        id(Integer.toString(n)); Data data = load(); var points = new TreeMap<>(data.points());
        points.put(n, point); save(new Data(data.radius(), points));
    }
    void remove(int n) throws Exception {
        Data data = load(); var points = new TreeMap<>(data.points());
        if (points.remove(n) == null) throw new IllegalArgumentException("That spawn ID is not saved.");
        save(new Data(data.radius(), points));
    }
    void radius(int radius) throws Exception { validateRadius(radius); save(new Data(radius, load().points())); }

    /** Square footprint, centered on the saved block; same floor only. */
    static List<int[]> offsets(int radius) {
        validateRadius(radius); List<int[]> result = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) result.add(new int[]{x, z});
        return result;
    }
    static List<Location> candidates(Point p, World world, int radius) {
        if (!world.getName().equals(p.world())) throw new IllegalArgumentException("Spawn point belongs to another world.");
        var result = new ArrayList<Location>();
        int y = (int)Math.floor(p.y());
        if (y <= world.getMinHeight() || y + 1 >= world.getMaxHeight()) return result;
        for (int[] offset : offsets(radius)) {
            int x = (int)Math.floor(p.x()) + offset[0], z = (int)Math.floor(p.z()) + offset[1];
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            var floor = world.getBlockAt(x, y - 1, z);
            // Full cubes and empty feet/head cells: deliberately reject slabs, stairs,
            // fluids, foliage and other partial blocks, even when some are walkable.
            if (!floor.getType().isOccluding() || !floor.getType().isSolid()) continue;
            String material = floor.getType().name();
            if (Set.of("MAGMA_BLOCK", "CACTUS", "POWDER_SNOW").contains(material)) continue;
            if (!world.getBlockAt(x, y, z).getType().isAir() || !world.getBlockAt(x, y + 1, z).getType().isAir()) continue;
            var candidate = new Location(world, x + 0.5, y, z + 0.5, p.yaw(), 0);
            if (world.getWorldBorder().isInside(candidate)) result.add(candidate);
        }
        return result;
    }
}
