package me.machihatten.terrain.core;

import static me.machihatten.terrain.core.TerrainEngine.*;

public record BrushSettings(int radius, Shape shape, int strength, int target, int blend,
                            Material material, Vegetation vegetation, boolean selection) {
    public enum Shape { SQUARE, CIRCLE, DIAMOND }
    public enum Material { GRASS, DIRT, STONE, SAND, GRAVEL, CLAY }
    public enum Vegetation { PLANTS, LEAVES, TREES, ALL }
    public BrushSettings {
        if (radius<1 || radius>31 || strength<1 || strength>100 || target< -2048 || target>2048 || blend<0 || blend>16
            || shape==null || material==null || vegetation==null) throw new IllegalArgumentException("terrain.error.settings");
    }
    public static BrushSettings defaults() { return new BrushSettings(4,Shape.CIRCLE,100,64,2,Material.GRASS,Vegetation.PLANTS,false); }
    public BrushSettings withRadius(int value) { return new BrushSettings(value,shape,strength,target,blend,material,vegetation,selection); }
    public BrushSettings withTarget(int value) { return new BrushSettings(radius,shape,strength,value,blend,material,vegetation,selection); }
    public boolean includes(Region region,int x,int z) {
        double cx=(region.minX()+region.maxX())/2.0, cz=(region.minZ()+region.maxZ())/2.0;
        double rx=(region.maxX()-region.minX()+1)/2.0, rz=(region.maxZ()-region.minZ()+1)/2.0;
        double dx=Math.abs(x-cx)/rx,dz=Math.abs(z-cz)/rz;
        return switch(shape) { case SQUARE -> true; case CIRCLE -> dx*dx+dz*dz<=1; case DIAMOND -> dx+dz<=1; };
    }
    public int edgeStrength(Region region,int x,int z){
        if(blend==0||shape==Shape.SQUARE)return 100;
        double rx=(region.maxX()-region.minX()+1)/2.0,rz=(region.maxZ()-region.minZ()+1)/2.0;
        double dx=Math.abs(x-(region.minX()+region.maxX())/2.0)/rx,dz=Math.abs(z-(region.minZ()+region.maxZ())/2.0)/rz;
        double distance=Math.min(rx,rz)*(1-(shape==Shape.CIRCLE?Math.hypot(dx,dz):dx+dz));
        double weight=Math.max(0,Math.min(1,distance/blend));
        return (int)Math.round(100*weight*weight*(3-2*weight));
    }
}
