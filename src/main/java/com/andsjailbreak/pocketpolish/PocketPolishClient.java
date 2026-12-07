package com.andsjailbreak.pocketpolish;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;

public class PocketPolishClient implements ClientModInitializer {

    private record Snapshot(int render, int sim, double entityScale, int blend, boolean shadows) {}

    private static final Snapshot LOW = new Snapshot(6, 5, 0.5, 0, false);
    private static final Snapshot BALANCED = new Snapshot(8, 6, 0.75, 1, false);

    private Snapshot original;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("pocket")
                .then(ClientCommandManager.literal("low")
                    .executes(ctx -> applyPreset(ctx.getSource(), LOW, "low")))
                .then(ClientCommandManager.literal("balanced")
                    .executes(ctx -> applyPreset(ctx.getSource(), BALANCED, "balanced")))
                .then(ClientCommandManager.literal("restore")
                    .executes(ctx -> restore(ctx.getSource())))
                .then(ClientCommandManager.literal("status")
                    .executes(ctx -> status(ctx.getSource())))
                .executes(ctx -> status(ctx.getSource()))));
    }

    private static Snapshot read(Options o) {
        return new Snapshot(
            o.renderDistance().get(),
            o.simulationDistance().get(),
            o.entityDistanceScaling().get(),
            o.biomeBlendRadius().get(),
            o.entityShadows().get());
    }

    private static void write(Options o, Snapshot s) {
        o.renderDistance().set(s.render());
        o.simulationDistance().set(s.sim());
        o.entityDistanceScaling().set(s.entityScale());
        o.biomeBlendRadius().set(s.blend());
        o.entityShadows().set(s.shadows());
    }

    private int applyPreset(FabricClientCommandSource src, Snapshot preset, String name) {
        Options o = Minecraft.getInstance().options;
        if (original == null) {
            original = read(o);
        }
        write(o, preset);
        o.save();
        src.sendFeedback(Component.literal("Pocket Polish: applied '" + name + "'. Use /pocket restore to undo."));
        return Command.SINGLE_SUCCESS;
    }

    private int restore(FabricClientCommandSource src) {
        if (original == null) {
            src.sendFeedback(Component.literal("Pocket Polish: nothing to restore yet."));
            return Command.SINGLE_SUCCESS;
        }
        Options o = Minecraft.getInstance().options;
        write(o, original);
        o.save();
        original = null;
        src.sendFeedback(Component.literal("Pocket Polish: previous settings restored."));
        return Command.SINGLE_SUCCESS;
    }

    private int status(FabricClientCommandSource src) {
        Snapshot s = read(Minecraft.getInstance().options);
        src.sendFeedback(Component.literal("Pocket Polish: render " + s.render()
            + ", simulation " + s.sim()
            + ", entity scale " + s.entityScale()
            + ", biome blend " + s.blend()
            + ", entity shadows " + s.shadows()));
        return Command.SINGLE_SUCCESS;
    }
}
