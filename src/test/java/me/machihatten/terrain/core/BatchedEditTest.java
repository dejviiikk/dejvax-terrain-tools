package me.machihatten.terrain.core;

import org.junit.jupiter.api.Test;
import java.util.*;
import static me.machihatten.terrain.core.TerrainEngine.*;
import static org.junit.jupiter.api.Assertions.*;

class BatchedEditTest {
    private static Plan<String> plan(){return new Plan<>(List.of(new Change<>(new Pos(0,65,0),"air","stone"),new Change<>(new Pos(1,65,0),"air","stone")));}
    private static void finish(BatchedEdit<String> job,TerrainEngineTest.FakeWorld w){for(int i=0;i<100&&!job.done();i++)job.step(w,p->true,1);assertTrue(job.done());}
    @Test void boundedStepsValidateBeforeAnyWriteAndUndoExactly(){
        var w=new TerrainEngineTest.FakeWorld();var p=plan();var edit=new BatchedEdit<>(p,true);
        edit.step(w,pos->true,1);assertEquals(0,w.writes);assertFalse(edit.done());
        finish(edit,w);assertEquals(BatchedEdit.Stage.COMPLETE,edit.stage());assertEquals("stone",w.get(new Pos(1,65,0)));
        finish(new BatchedEdit<>(p,false),w);assertEquals("air",w.get(new Pos(1,65,0)));
    }
    @Test void cancellationRollsBackPartialWrites(){
        var w=new TerrainEngineTest.FakeWorld();var edit=new BatchedEdit<>(plan(),true);
        while(edit.written()==0)edit.step(w,p->true,1);
        edit.cancel();finish(edit,w);assertEquals(BatchedEdit.Stage.FAILED,edit.stage());assertEquals("air",w.get(new Pos(0,65,0)));
    }
    @Test void interveningEditIsNotOverwrittenByRollback(){
        var w=new TerrainEngineTest.FakeWorld();var edit=new BatchedEdit<>(plan(),true);
        while(edit.written()==0)edit.step(w,p->true,1);
        w.blocks.put(new Pos(0,65,0),"chest");edit.cancel();finish(edit,w);
        assertEquals("chest",w.get(new Pos(0,65,0)));assertEquals("terrain.error.rollback",edit.error());
    }
    @Test void protectionChangeStopsValidationBeforeWrites(){
        var w=new TerrainEngineTest.FakeWorld();var edit=new BatchedEdit<>(plan(),true);
        edit.step(w,p->false,20);assertTrue(edit.done());assertEquals(0,w.writes);
    }
    @Test void writeFailureRestoresPreviousBlocks(){
        var w=new TerrainEngineTest.FakeWorld();w.failAt=2;var edit=new BatchedEdit<>(plan(),true);finish(edit,w);
        assertEquals(BatchedEdit.Stage.FAILED,edit.stage());assertEquals("air",w.get(new Pos(0,65,0)));
    }
    @Test void incrementalColumnsEqualOriginalEngine(){
        var w=new TerrainEngineTest.FakeWorld();var r=new Region(new Pos(0,0,0),new Pos(4,100,4));
        for(var mode:Mode.values()){
            int amount=mode==Mode.LEVEL?67:2;
            var old=TerrainEngine.plan(w,r,List.of(),mode,amount,2,"grass");List<Change<String>> changes=new ArrayList<>();
            for(int x=r.minX();x<=r.maxX();x++)for(int z=r.minZ();z<=r.maxZ();z++)changes.addAll(TerrainEngine.column(w,r,List.of(),mode,amount,2,"grass",x,z,100).changes());
            assertEquals(old,new Plan<>(changes));
        }
    }
    @Test void brushShapesAndStrengthAreBounded(){
        var square=new BrushSettings(3,BrushSettings.Shape.SQUARE,100,64,0,BrushSettings.Material.GRASS,BrushSettings.Vegetation.PLANTS,false);
        var circle=new BrushSettings(3,BrushSettings.Shape.CIRCLE,100,64,0,BrushSettings.Material.GRASS,BrushSettings.Vegetation.PLANTS,false);
        var r=new Region(new Pos(-3,0,-3),new Pos(3,0,3));
        assertTrue(square.includes(r,3,3));assertFalse(circle.includes(r,3,3));assertTrue(circle.includes(r,0,0));
        assertThrows(IllegalArgumentException.class,()->new BrushSettings(32,BrushSettings.Shape.CIRCLE,100,64,0,BrushSettings.Material.GRASS,BrushSettings.Vegetation.ALL,false));
    }
}
