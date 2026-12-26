package com.doomstory;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DoomStory.MODID)
public class DoomCommand {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("doom")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("build").executes(c -> build(c.getSource())))
                .then(Commands.literal("save").executes(c -> save(c.getSource())))
                .then(Commands.literal("play").executes(c -> scene(c.getSource(), 1, true)))
                .then(Commands.literal("scene")
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, Script.SCENES.length))
                                .executes(c -> scene(c.getSource(), IntegerArgumentType.getInteger(c, "number"), false))))
                .then(Commands.literal("next").executes(c -> scene(c.getSource(), Director.lastScene + 1, false)))
                .then(Commands.literal("reset").executes(c -> {
                    Director.reset(c.getSource().getPlayerOrException());
                    return say(c.getSource(), "Set reset ho gaya.");
                }))
                .then(Commands.literal("camera")
                        .then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                            Director.cinematicCamera = BoolArgumentType.getBool(c, "on");
                            return say(c.getSource(), "Cinematic camera: " + (Director.cinematicCamera ? "on" : "off"));
                        }))));
    }

    private static int say(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int fail(CommandSourceStack source, String text) {
        source.sendFailure(Component.literal(text));
        return 0;
    }

    private static int build(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Director.reset(player);
        // The house goes north of you; castle and statue go to its east
        BlockPos origin = player.blockPosition().offset(-8, -1, -14);
        House.Data data = House.data(player.serverLevel());
        data.origin = origin;
        data.dirty = false;
        data.complete = true;
        data.setDirty();
        House.build(player.serverLevel(), origin);
        return say(source, "Ghar aur mahal ban gaye. Ab: /doom play  ya  /doom scene 1");
    }

    private static int save(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle /doom build chalao.");
        if (Director.isRunning() || data.dirty) return fail(source, "Pehle /doom reset, phir apni tabdeeli karke save karo.");
        return House.save(player.serverLevel(), data.origin)
                ? say(source, "Set save ho gaya.")
                : fail(source, "Save nahi ho saka, latest.log dekho.");
    }

    private static int scene(CommandSourceStack source, int number, boolean playAll) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (number > Script.SCENES.length) return fail(source, "Ye aakhri scene tha. /doom reset");
        House.Data data = House.data(player.serverLevel());
        if (data.origin == null || !data.complete) return fail(source, "Pehle khali jagah par /doom build chalao.");
        Director.start(player, number, playAll);
        return 1;
    }
}
