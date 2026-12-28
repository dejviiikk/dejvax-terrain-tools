package me.machihatten.terrain;

import me.machihatten.terrain.core.TerrainEngine.Mode;

public enum ToolKind {
    SELECTION_WAND(null), FLATTEN_TOOL(Mode.LEVEL), SMOOTH_TOOL(Mode.SMOOTH),
    RAISE_TOOL(Mode.RAISE), LOWER_TOOL(Mode.LOWER), VEGETATION_TOOL(Mode.CLEAR), TERRAIN_INSPECTOR(null);
    public final Mode mode;
    ToolKind(Mode mode){this.mode=mode;}
    public String id(){return name().toLowerCase(java.util.Locale.ROOT);}
}
