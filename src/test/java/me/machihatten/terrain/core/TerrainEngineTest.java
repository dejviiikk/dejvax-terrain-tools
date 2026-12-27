package me.machihatten.terrain.core;

import org.junit.jupiter.api.Test;
import java.util.*;
import static me.machihatten.terrain.core.TerrainEngine.*;
import static org.junit.jupiter.api.Assertions.*;

class TerrainEngineTest {
    static final class FakeWorld implements World<String> {
        final Map<Pos,String> blocks = new HashMap<>();
        final Set<Pos> entities = new HashSet<>();
        final Map<String,Integer> heights = new HashMap<>();
        boolean loaded = true;
        int failAt = -1, writes;
        @Override public int height(int x,int z) { return heights.getOrDefault(x+":"+z,64); }
        @Override public int minY() { return -64; }
        @Override public int maxY() { return 320; }
        @Override public String get(Pos p) { return blocks.getOrDefault(p,p.y()<=height(p.x(),p.z()) ? "dirt" : "air"); }
        @Override public boolean air(String s) { return s.equals("air"); }
        @Override public boolean vegetation(String s) { return s.equals("leaf"); }
        @Override public boolean natural(String s) { return Set.of("dirt","grass","stone").contains(s); }
        @Override public boolean fluid(String s) { return s.equals("water"); }
        @Override public boolean blockEntity(Pos p) { return entities.contains(p); }
        @Override public boolean loaded(int x,int z) { return loaded; }
        @Override public String airState() { return "air"; }
        @Override public String fillState() { return "dirt"; }
        @Override public void set(Pos p,String s) {
            if (++writes == failAt) throw new IllegalStateException("injected write failure");
            blocks.put(p,s);
        }
    }
    private static Region region(int size) { return new Region(new Pos(0,0,0),new Pos(size-1,100,size-1)); }
    private static Plan<String> make(FakeWorld w,Mode mode,int amount) {
        return plan(w,region(1),List.of(),mode,amount,0,"grass");
    }
    @Test void previewNeverWritesAndRaiseHasExactCount() {
        var w = new FakeWorld(); var p = make(w,Mode.RAISE,3);
        assertEquals(3,p.changes().size()); assertEquals(0,w.writes);
        p.apply(w,true); assertEquals("grass",w.get(new Pos(0,67,0)));
    }
    @Test void lowerAndLevelProduceFlatSurface() {
        for (Mode mode : List.of(Mode.LOWER,Mode.LEVEL)) {
            var w = new FakeWorld(); var p = make(w,mode,mode==Mode.LEVEL ? 62 : 2);
            p.apply(w,true); assertEquals("grass",w.get(new Pos(0,62,0)));
            assertEquals("air",w.get(new Pos(0,64,0)));
        }
    }
    @Test void undoRedoRestoresExactSnapshot() {
        var w = new FakeWorld(); var p = make(w,Mode.RAISE,2);
        p.apply(w,true); p.apply(w,false);
        assertEquals("dirt",w.get(new Pos(0,64,0))); assertEquals("air",w.get(new Pos(0,66,0)));
        p.apply(w,true); assertEquals("grass",w.get(new Pos(0,66,0)));
    }
    @Test void staleSnapshotRejectsWholeTransactionBeforeWriting() {
        var w = new FakeWorld(); var p = make(w,Mode.RAISE,2);
        w.blocks.put(new Pos(0,66,0),"chest");
        assertThrows(IllegalArgumentException.class,() -> p.apply(w,true)); assertEquals(0,w.writes);
    }
    @Test void writeFailureRollsBackAlreadyWrittenBlocks() {
        var w = new FakeWorld(); var p = make(w,Mode.RAISE,3); w.failAt = 3;
        assertThrows(IllegalStateException.class,() -> p.apply(w,true));
        for (var c : p.changes()) assertEquals(c.before(),w.get(c.pos()));
    }
    @Test void waterAndAdjacentShoreAreUntouched() {
        for (int x : List.of(0,1)) {
            var w = new FakeWorld(); w.blocks.put(new Pos(x,64,0),"water");
            assertTrue(make(w,Mode.LOWER,3).changes().isEmpty());
        }
    }
    @Test void caveBelowCutIsPreserved() {
        var w = new FakeWorld(); w.blocks.put(new Pos(0,50,0),"air");
        assertTrue(make(w,Mode.LOWER,3).changes().isEmpty());
    }
    @Test void markedNaturalMaterialBuildingIsPreserved() {
        var w = new FakeWorld();
        assertTrue(plan(w,region(1),List.of(new Region(new Pos(0,64,0),new Pos(0,70,0))),Mode.RAISE,3,0,"grass").changes().isEmpty());
    }
    @Test void chestAndUnrecognizedBuildingMaterialArePreserved() {
        var w = new FakeWorld(); w.entities.add(new Pos(0,64,0));
        assertTrue(make(w,Mode.RAISE,2).changes().isEmpty());
        w.entities.clear(); w.blocks.put(new Pos(0,65,0),"brick");
        assertTrue(make(w,Mode.RAISE,2).changes().isEmpty());
    }
    @Test void vegetationClearingDoesNotRemoveGround() {
        var w = new FakeWorld(); w.blocks.put(new Pos(0,65,0),"leaf");
        var p = make(w,Mode.CLEAR,0); assertEquals(1,p.changes().size()); p.apply(w,true);
        assertEquals("dirt",w.get(new Pos(0,64,0))); assertEquals("air",w.get(new Pos(0,65,0)));
    }
    @Test void paintingOnlyChangesSurface() {
        var w = new FakeWorld(); var p = make(w,Mode.SURFACE,0);
        assertEquals(1,p.changes().size()); assertEquals(new Pos(0,64,0),p.changes().getFirst().pos());
    }
    @Test void blendKeepsOutsideBoundaryAtOriginalHeight() {
        var w = new FakeWorld(); var p = plan(w,region(7),List.of(),Mode.LEVEL,70,2,"grass");
        assertFalse(p.changes().stream().anyMatch(c -> c.pos().x()==0 && c.pos().y()>64));
        assertTrue(p.changes().stream().anyMatch(c -> c.pos().equals(new Pos(3,70,3))));
    }
    @Test void smoothingUsesOriginalNeighborHeights() {
        var w = new FakeWorld(); w.heights.put("0:0",73);
        var p = make(w,Mode.SMOOTH,0); p.apply(w,true);
        assertEquals("grass",w.get(new Pos(0,65,0))); assertEquals("air",w.get(new Pos(0,66,0)));
    }
    @Test void oversizedAndOverflowingSelectionsFail() {
        assertThrows(IllegalArgumentException.class,() -> region(65).validate());
        assertThrows(IllegalArgumentException.class,() -> new Region(new Pos(Integer.MIN_VALUE,0,0),new Pos(Integer.MAX_VALUE,0,0)).validate());
    }
    @Test void excessiveDepthAndUnloadedChunksFail() {
        var w = new FakeWorld(); assertThrows(IllegalArgumentException.class,() -> make(w,Mode.LEVEL,100));
        w.loaded = false; assertThrows(IllegalArgumentException.class,() -> make(w,Mode.RAISE,1));
    }
    @Test void blockBudgetRejectsTheEntirePlan() {
        var w = new FakeWorld();
        assertThrows(IllegalArgumentException.class,() -> plan(w,region(64),List.of(),Mode.RAISE,10,0,"grass"));
        assertEquals(0,w.writes);
    }
    @Test void plansAreImmutable() {
        var p = make(new FakeWorld(),Mode.RAISE,1);
        assertThrows(UnsupportedOperationException.class,() -> p.changes().clear());
    }
}
