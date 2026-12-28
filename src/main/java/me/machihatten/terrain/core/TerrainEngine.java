package me.machihatten.terrain.core;

import java.util.*;

/** Pure planning engine: never mutates the world while calculating a preview. */
public final class TerrainEngine {
    public static final int MAX_COLUMNS = 4096;
    public static final int MAX_CHANGES = 32768;
    public static final int MAX_DEPTH = 32;
    public record Pos(int x, int y, int z) {}
    public record Region(Pos a, Pos b) {
        public int minX() { return Math.min(a.x, b.x); }
        public int maxX() { return Math.max(a.x, b.x); }
        public int minZ() { return Math.min(a.z, b.z); }
        public int maxZ() { return Math.max(a.z, b.z); }
        public boolean contains(Pos p) {
            return p.x >= minX() && p.x <= maxX() && p.z >= minZ() && p.z <= maxZ()
                && p.y >= Math.min(a.y, b.y) && p.y <= Math.max(a.y, b.y);
        }
        public void validate() {
            long width = (long) maxX() - minX() + 1;
            long length = (long) maxZ() - minZ() + 1;
            if (width > MAX_COLUMNS || length > MAX_COLUMNS || width * length > MAX_COLUMNS)
                throw new IllegalArgumentException("Vyber smi mit nejvyse " + MAX_COLUMNS + " sloupcu.");
        }
    }
    public enum Mode { LEVEL, RAISE, LOWER, SMOOTH, CLEAR, SURFACE }
    public interface World<S> {
        int height(int x, int z);
        int minY();
        int maxY();
        S get(Pos p);
        boolean air(S state);
        boolean vegetation(S state);
        boolean natural(S state);
        boolean fluid(S state);
        boolean blockEntity(Pos p);
        boolean loaded(int x, int z);
        S airState();
        S fillState();
        void set(Pos p, S state);
    }
    public record Change<S>(Pos pos, S before, S after) {}
    public record Plan<S>(List<Change<S>> changes) {
        public Plan { changes = List.copyOf(changes); }
        /** Validate the entire snapshot before applying anything; reject stale previews/history. */
        public void apply(World<S> world, boolean forward) {
            for (Change<S> c : changes) {
                if (!world.loaded(c.pos.x, c.pos.z)
                    || !Objects.equals(world.get(c.pos), forward ? c.before : c.after))
                    throw new IllegalArgumentException("Svet se zmenil nebo neni nacten. Operace byla zrusena.");
            }
            int attempted = 0;
            try {
                for (Change<S> c : changes) {
                    attempted++;
                    world.set(c.pos, forward ? c.after : c.before);
                }
            } catch (RuntimeException failure) {
                for (int i = attempted-1; i >= 0; i--) {
                    Change<S> c = changes.get(i);
                    try { world.set(c.pos, forward ? c.before : c.after); }
                    catch (RuntimeException rollbackFailure) { failure.addSuppressed(rollbackFailure); }
                }
                throw new IllegalStateException("Zapis selhal; byl proveden pokus o obnoveni puvodnich bloku.",failure);
            }
        }
    }

    public static <S> Plan<S> plan(World<S> w, Region r, List<Region> protectedRegions,
                                   Mode mode, int amount, int blend, S surface) {
        return planRange(w,r,protectedRegions,mode,amount,blend,surface,r.minX(),r.maxX(),r.minZ(),r.maxZ(),100);
    }
    /** Same engine and boundary blending, restricted to one column for bounded server ticks. */
    public static <S> Plan<S> column(World<S> w, Region r, List<Region> protections,
                                    Mode mode, int amount, int blend, S surface, int x, int z, int strength) {
        return planRange(w,r,protections,mode,amount,blend,surface,x,x,z,z,strength);
    }
    private static <S> Plan<S> planRange(World<S> w, Region r, List<Region> protectedRegions,
                                   Mode mode, int amount, int blend, S surface,
                                   int minX,int maxX,int minZ,int maxZ,int strength) {
        r.validate();
        if (amount < -2048 || amount > 2048 || blend < 0 || blend > 16 || strength < 1 || strength > 100)
            throw new IllegalArgumentException("Neplatna vyska nebo sirka prechodu.");
        // Read a halo before planning so smoothing is independent of traversal order.
        Map<Long, Integer> heights = new HashMap<>();
        int halo = 1;
        for (int x = minX - halo; x <= maxX + halo; x++) {
            for (int z = minZ - halo; z <= maxZ + halo; z++) {
                if (!w.loaded(x, z)) throw new IllegalArgumentException("Nejprve nactete vsechny chunky vyberu.");
                heights.put(key(x, z), w.height(x, z));
            }
        }
        List<Change<S>> changes = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            int current = heights.get(key(x, z));
            int target = switch (mode) {
                case LEVEL -> amount;
                case RAISE -> current + amount;
                case LOWER -> current - amount;
                case SMOOTH -> {
                    int sum = 0;
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                        sum += heights.get(key(x + dx, z + dz));
                    yield Math.round(sum / 9f);
                }
                default -> current;
            };
            target = (int)Math.round(current + (target-current) * strength / 100.0);
            int edge = Math.min(Math.min(x-r.minX(), r.maxX()-x), Math.min(z-r.minZ(), r.maxZ()-z));
            if (blend > 0) {
                double weight = Math.min(1.0, edge / (double) blend);
                weight = weight * weight * (3 - 2 * weight);
                target = (int) Math.round(current + (target-current) * weight);
            }
            if (target < w.minY()+1 || target >= w.maxY()-MAX_DEPTH || Math.abs(target-current) > MAX_DEPTH)
                throw new IllegalArgumentException("Zmena presahuje vyskovy limit nebo hloubku 32 bloku.");
            int low = Math.min(current, target), high = Math.max(current, target) + MAX_DEPTH;
            boolean skip = false;
            // Conservatively skip columns touching water, marked buildings or non-natural blocks.
            for (int y = low-1; y <= high; y++) {
                Pos p = new Pos(x,y,z); S s = w.get(p);
                if (w.fluid(s) || w.blockEntity(p) || protectedRegions.stream().anyMatch(v -> v.contains(p))
                    || (!w.air(s) && !w.natural(s) && !w.vegetation(s))) { skip = true; break; }
                // Leave a one-block buffer around liquids, including waterlogged blocks.
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                    if (w.fluid(w.get(new Pos(x+dx,y,z+dz)))) skip = true;
                if (skip) break;
            }
            if (skip) continue;
            // Do not fill through a cave or an overhang: require solid support under the cut.
            for (int y = low-1; y >= Math.max(w.minY(), low-MAX_DEPTH); y--)
                if (w.air(w.get(new Pos(x,y,z))) || w.fluid(w.get(new Pos(x,y,z)))) { skip = true; break; }
            if (skip) continue;
            for (int y = low; y <= high; y++) {
                Pos p = new Pos(x,y,z); S before = w.get(p), after = before;
                if (mode == Mode.CLEAR) {
                    if (w.vegetation(before)) after = w.airState();
                } else if (mode == Mode.SURFACE) {
                    if (y == current && !w.air(before)) after = surface;
                } else {
                    if (y > target && (y <= current || w.vegetation(before))) after = w.airState();
                    else if (y <= target) after = y == target ? surface : w.fillState();
                }
                if (!Objects.equals(before, after)) {
                    changes.add(new Change<>(p, before, after));
                    if (changes.size() > MAX_CHANGES) throw new IllegalArgumentException("Operace presahuje 32768 zmen bloku.");
                }
            }
        }
        return new Plan<>(changes);
    }
    private static long key(int x, int z) { return ((long)x << 32) ^ (z & 0xffffffffL); }
    private TerrainEngine() {}
}
