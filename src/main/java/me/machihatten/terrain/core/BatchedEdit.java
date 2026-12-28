package me.machihatten.terrain.core;

import java.util.*;
import java.util.function.Predicate;
import static me.machihatten.terrain.core.TerrainEngine.*;

/** Server-thread transaction: bounded validation, writes and conditional rollback. */
public final class BatchedEdit<S> {
    public enum Stage { VALIDATING, APPLYING, ROLLING_BACK, COMPLETE, FAILED }
    private final Plan<S> plan;
    private final boolean forward;
    private Stage stage=Stage.VALIDATING;
    private int validated,written,rollback;
    private boolean cancel;
    private String error="";
    public BatchedEdit(Plan<S> plan,boolean forward) { this.plan=plan;this.forward=forward; }
    public Stage stage(){return stage;}
    public int written(){return written;}
    public int total(){return plan.changes().size();}
    public String error(){return error;}
    public boolean done(){return stage==Stage.COMPLETE || stage==Stage.FAILED;}
    public void cancel(){cancel=true;}
    public void step(World<S> world,Predicate<Pos> safe,int budget) {
        if(budget<1)throw new IllegalArgumentException("budget");
        for(int n=0;n<budget&&!done();n++){
            if(cancel && stage!=Stage.ROLLING_BACK){error="terrain.error.cancelled";stage=Stage.ROLLING_BACK;rollback=written;}
            if(stage==Stage.ROLLING_BACK){
                if(rollback==0){stage=Stage.FAILED;continue;}
                var c=plan.changes().get(--rollback);
                // Never overwrite another editor's intervening change during rollback.
                if(!world.loaded(c.pos().x(),c.pos().z())){error="terrain.error.rollback";continue;}
                if(Objects.equals(world.get(c.pos()),after(c))) {
                    try{world.set(c.pos(),before(c));}catch(RuntimeException e){error="terrain.error.rollback";}
                }else if(!Objects.equals(world.get(c.pos()),before(c)))error="terrain.error.rollback";
                continue;
            }
            int index=stage==Stage.VALIDATING?validated:written;
            if(index==total()){
                if(stage==Stage.VALIDATING){stage=Stage.APPLYING;continue;}
                stage=Stage.COMPLETE;continue;
            }
            var c=plan.changes().get(index);
            if(!world.loaded(c.pos().x(),c.pos().z()) || !safe.test(c.pos())
                || !Objects.equals(world.get(c.pos()),before(c))) {
                error="terrain.error.stale";stage=Stage.ROLLING_BACK;rollback=written;continue;
            }
            if(stage==Stage.VALIDATING){validated++;continue;}
            try {world.set(c.pos(),after(c));written++;}
            catch(RuntimeException e){error="terrain.error.write";stage=Stage.ROLLING_BACK;rollback=written+1;}
        }
    }
    private S before(Change<S> c){return forward?c.before():c.after();}
    private S after(Change<S> c){return forward?c.after():c.before();}
}
