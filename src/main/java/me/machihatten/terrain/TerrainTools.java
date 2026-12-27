package me.machihatten.terrain;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import me.machihatten.terrain.core.TerrainEngine;
import me.machihatten.terrain.core.TerrainEngine.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static net.minecraft.commands.Commands.*;

public final class TerrainTools implements ModInitializer {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private final Map<UUID, Session> sessions = new HashMap<>();
    private Protection[] protections = new Protection[0];
    private record Protection(String dimension, Region region) {}
    private record Request(Region region, Mode mode, int amount, int blend, BlockState surface) {}
    private static final class Session {
        String dimension;
        Pos a, b;
        int blend = 2;
        BlockState surface = Blocks.GRASS_BLOCK.defaultBlockState();
        Request request;
        Plan<BlockState> pending;
        long expires;
        final Deque<Plan<BlockState>> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    }

    @Override public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Path file = protectionPath(server);
            try {
                protections = Files.exists(file) ? JSON.fromJson(Files.readString(file), Protection[].class) : new Protection[0];
                if (protections == null || Arrays.stream(protections).anyMatch(p -> p == null || p.dimension == null
                    || p.region == null || p.region.a() == null || p.region.b() == null))
                    throw new IllegalStateException("Neplatny soubor ochrannych oblasti: " + file);
            } catch (IOException | com.google.gson.JsonParseException e) {
                throw new IllegalStateException("Nelze nacist ochranu staveb: " + file, e);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> { sessions.clear(); protections = new Protection[0]; });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> sessions.remove(handler.getPlayer().getUUID()));
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> {
            var root = literal("dtt").requires(hasPermission(LEVEL_GAMEMASTERS)).executes(c -> run(c, s -> {
                say(c.getSource(), "Dejvax Terrain Tools 0.1.0 ALPHA | pos1, pos2, level <y>, raise/lower <1..32>, smooth, clear, surface <grass|dirt|stone|sand|gravel|clay>, blend <0..16>, preview, apply, cancel, undo, redo, protect, unprotect");
                return 1;
            }));
            for (String corner : List.of("pos1", "pos2")) {
                root.then(literal(corner).executes(c -> setCorner(c, corner, c.getSource().getPlayerOrException().blockPosition()))
                    .then(argument("pos", BlockPosArgument.blockPos()).executes(c -> setCorner(c, corner, BlockPosArgument.getBlockPos(c,"pos")))));
            }
            root.then(literal("level").then(argument("y", IntegerArgumentType.integer(-2048,2048))
                .executes(c -> preview(c, Mode.LEVEL, IntegerArgumentType.getInteger(c,"y")))));
            for (Mode mode : List.of(Mode.RAISE, Mode.LOWER)) root.then(literal(mode.name().toLowerCase(Locale.ROOT))
                .then(argument("blocks", IntegerArgumentType.integer(1,32)).executes(c -> preview(c,mode,IntegerArgumentType.getInteger(c,"blocks")))));
            for (Mode mode : List.of(Mode.SMOOTH, Mode.CLEAR)) root.then(literal(mode.name().toLowerCase(Locale.ROOT)).executes(c -> preview(c,mode,0)));
            root.then(literal("surface").then(argument("material", StringArgumentType.word())
                .suggests((c,b) -> { for (String v : List.of("grass","dirt","stone","sand","gravel","clay")) b.suggest(v); return b.buildFuture(); })
                .executes(c -> run(c, s -> {
                    s.surface = switch(StringArgumentType.getString(c,"material")) {
                        case "grass" -> Blocks.GRASS_BLOCK.defaultBlockState();
                        case "dirt" -> Blocks.DIRT.defaultBlockState();
                        case "stone" -> Blocks.STONE.defaultBlockState();
                        case "sand" -> Blocks.SAND.defaultBlockState();
                        case "gravel" -> Blocks.GRAVEL.defaultBlockState();
                        case "clay" -> Blocks.CLAY.defaultBlockState();
                        default -> throw new IllegalArgumentException("Neznamy material.");
                    };
                    s.pending = null;
                    say(c.getSource(), "Material nastaven; pro zmenu povrchu pouzijte /dtt paint."); return 1;
                }))));
            root.then(literal("paint").executes(c -> preview(c,Mode.SURFACE,0)));
            root.then(literal("blend").then(argument("width",IntegerArgumentType.integer(0,16)).executes(c -> run(c,s -> {
                s.blend = IntegerArgumentType.getInteger(c,"width"); s.pending = null;
                say(c.getSource(), "Sirka prechodu: " + s.blend); return 1;
            }))));
            root.then(literal("preview").executes(c -> run(c,s -> {
                if (s.pending == null) throw new IllegalArgumentException("Nejprve vyberte operaci.");
                say(c.getSource(), "Nahled: " + s.pending.changes().size() + " zmen bloku. /dtt apply (platnost 60 sekund)"); return 1;
            })));
            root.then(literal("cancel").executes(c -> run(c,s -> { s.pending = null; say(c.getSource(),"Nahled zrusen."); return 1; })));
            root.then(literal("apply").executes(c -> run(c,s -> {
                if (s.pending == null || System.nanoTime() > s.expires) { s.pending = null; throw new IllegalArgumentException("Nahled chybi nebo vyprsel."); }
                Plan<BlockState> fresh = plan(c.getSource(),s.request);
                if (!fresh.equals(s.pending)) { s.pending = null; throw new IllegalArgumentException("Svet nebo ochrany se zmenily. Vytvorte novy nahled."); }
                s.pending.apply(new MinecraftWorld(c.getSource().getLevel()),true);
                s.undo.push(s.pending); while (s.undo.size()>8) s.undo.removeLast();
                s.redo.clear(); int count = s.pending.changes().size(); s.pending = null;
                say(c.getSource(),"Provedeno: " + count + " zmen bloku."); return count;
            })));
            for (boolean forward : List.of(false,true)) root.then(literal(forward ? "redo" : "undo").executes(c -> run(c,s -> {
                Deque<Plan<BlockState>> from = forward ? s.redo : s.undo, to = forward ? s.undo : s.redo;
                if (from.isEmpty()) throw new IllegalArgumentException("Historie je prazdna.");
                for (var change : from.peek().changes()) if (protectedAt(c.getSource(),change.pos()))
                    throw new IllegalArgumentException("Historie zasahuje do chranene oblasti.");
                from.peek().apply(new MinecraftWorld(c.getSource().getLevel()),forward);
                int count = from.peek().changes().size(); to.push(from.pop()); s.pending = null;
                say(c.getSource(),"Historie obnovena: " + count + " bloku."); return count;
            })));
            root.then(literal("protect").executes(c -> protection(c,true)));
            root.then(literal("unprotect").executes(c -> protection(c,false)));
            dispatcher.register(root);
        });
    }
    private int setCorner(CommandContext<CommandSourceStack> c, String corner, net.minecraft.core.BlockPos p) throws CommandSyntaxException {
        return run(c,s -> {
            if (corner.equals("pos1")) s.a = new Pos(p.getX(),p.getY(),p.getZ()); else s.b = new Pos(p.getX(),p.getY(),p.getZ());
            s.pending = null; say(c.getSource(),corner + ": " + p.toShortString()); return 1;
        });
    }
    private int preview(CommandContext<CommandSourceStack> c, Mode mode, int amount) throws CommandSyntaxException {
        return run(c,s -> {
            s.pending = null;
            s.request = new Request(selection(s),mode,amount,s.blend,s.surface);
            s.pending = plan(c.getSource(),s.request); s.expires = System.nanoTime() + 60_000_000_000L;
            say(c.getSource(),"Nahled " + mode + ": " + s.pending.changes().size() + " zmen bloku. /dtt apply nebo /dtt cancel"); return 1;
        });
    }
    private Plan<BlockState> plan(CommandSourceStack source, Request request) {
        List<Region> regions = Arrays.stream(protections).filter(p -> p.dimension.equals(dimension(source))).map(Protection::region).toList();
        return TerrainEngine.plan(new MinecraftWorld(source.getLevel()),request.region,regions,request.mode,request.amount,request.blend,request.surface);
    }
    private int protection(CommandContext<CommandSourceStack> c, boolean add) throws CommandSyntaxException {
        return run(c,s -> {
            Region region = selection(s); region.validate();
            // Normalize corners so selecting the same cuboid in reverse still removes it.
            region = new Region(new Pos(region.minX(),Math.min(region.a().y(),region.b().y()),region.minZ()),
                new Pos(region.maxX(),Math.max(region.a().y(),region.b().y()),region.maxZ()));
            Protection value = new Protection(dimension(c.getSource()),region);
            List<Protection> next = new ArrayList<>(List.of(protections));
            if (add) {
                if (next.size() >= 1024) throw new IllegalArgumentException("Limit 1024 ochrannych oblasti.");
                if (!next.contains(value)) next.add(value);
            } else if (!next.remove(value)) throw new IllegalArgumentException("Vyber neodpovida ulozene ochrane.");
            Path file = protectionPath(c.getSource().getServer()), temp = file.resolveSibling(file.getFileName()+".tmp");
            try {
                Files.createDirectories(file.getParent()); Files.writeString(temp,JSON.toJson(next));
                Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
            } catch(IOException e) { throw new IllegalStateException("Ochranu nelze ulozit.",e); }
            protections = next.toArray(Protection[]::new);
            sessions.values().forEach(v -> v.pending = null);
            say(c.getSource(),add ? "Ochrana stavby ulozena do sveta." : "Ochrana vyberu odebrana."); return 1;
        });
    }
    private boolean protectedAt(CommandSourceStack source, Pos pos) {
        return Arrays.stream(protections).anyMatch(p -> p.dimension.equals(dimension(source)) && p.region.contains(pos));
    }
    private static Path protectionPath(MinecraftServer server) { return server.getWorldPath(LevelResource.ROOT).resolve("data/dejvax-terrain-protections.json"); }
    private static String dimension(CommandSourceStack source) { return source.getLevel().dimension().toString(); }
    private static Region selection(Session s) {
        if (s.a == null || s.b == null) throw new IllegalArgumentException("Nastavte /dtt pos1 a /dtt pos2.");
        return new Region(s.a,s.b);
    }
    private int run(CommandContext<CommandSourceStack> context, java.util.function.ToIntFunction<Session> action) throws CommandSyntaxException {
        var source = context.getSource(); UUID id = source.getPlayerOrException().getUUID();
        Session session = sessions.computeIfAbsent(id,k -> new Session());
        if (!Objects.equals(session.dimension,dimension(source))) {
            session = new Session(); session.dimension = dimension(source); sessions.put(id,session);
        }
        try { return action.applyAsInt(session); }
        catch (IllegalArgumentException | IllegalStateException e) { source.sendFailure(Component.literal(e.getMessage())); return 0; }
    }
    private static void say(CommandSourceStack source, String text) { source.sendSuccess(() -> Component.literal(text),false); }
}
