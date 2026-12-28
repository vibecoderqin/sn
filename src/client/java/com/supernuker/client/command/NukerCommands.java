package com.supernuker.client.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.supernuker.client.SuperNukerClient;
import com.supernuker.client.config.BlockCorner;
import com.supernuker.client.config.BreakAction;
import com.supernuker.client.config.BreakDirection;
import com.supernuker.client.config.ConfigManager;
import com.supernuker.client.config.ListMode;
import com.supernuker.client.config.NoSwingMode;
import com.supernuker.client.config.NukeCube;
import com.supernuker.client.config.NukerConfig;
import com.supernuker.client.config.OrderMode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NukerCommands {
    private static final Pattern POINT_PATTERN = Pattern.compile("pos([1-9]\\d{0,5})");

    private NukerCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> {
            dispatcher.register(root("supernuker"));
            dispatcher.register(root("sn"));
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> root(String name) {
        return ClientCommands.literal(name)
                .executes(context -> {
                    SuperNukerClient.requestScreen();
                    return 1;
                })
                .then(ClientCommands.literal("gui").executes(context -> {
                    SuperNukerClient.requestScreen();
                    return 1;
                }))
                .then(ClientCommands.literal("toggle").executes(context -> {
                    SuperNukerClient.engine().toggle();
                    return 1;
                }))
                .then(ClientCommands.literal("on").executes(context -> {
                    SuperNukerClient.engine().setEnabled(true);
                    return 1;
                }))
                .then(ClientCommands.literal("off").executes(context -> {
                    SuperNukerClient.engine().setEnabled(false);
                    return 1;
                }))
                .then(ClientCommands.literal("status").executes(context -> {
                    status(context.getSource());
                    return 1;
                }))
                .then(cubeCommands())
                .then(listCommands())
                .then(setCommands())
                .then(pointCommand());
    }

    private static RequiredArgumentBuilder<FabricClientCommandSource, String> pointCommand() {
        RequiredArgumentBuilder<FabricClientCommandSource, String> point = ClientCommands.argument("point", StringArgumentType.word());
        point.suggests((context, builder) -> {
            List<String> names = new ArrayList<>();
            for (int i = 1; i <= (ConfigManager.get().cubes.size() + 1) * 2; i++) {
                names.add("pos" + i);
            }
            return SharedSuggestionProvider.suggest(names, builder);
        });
        point.executes(context -> {
            BlockPos pos = context.getSource().getClient().player.blockPosition();
            return setPoint(context, new BlockCorner(pos.getX(), pos.getY(), pos.getZ()));
        });
        point.then(ClientCommands.argument("x", IntegerArgumentType.integer())
                .then(ClientCommands.argument("y", IntegerArgumentType.integer())
                        .then(ClientCommands.argument("z", IntegerArgumentType.integer()).executes(context -> setPoint(
                                context,
                                new BlockCorner(
                                        IntegerArgumentType.getInteger(context, "x"),
                                        IntegerArgumentType.getInteger(context, "y"),
                                        IntegerArgumentType.getInteger(context, "z")))))));
        return point;
    }

    private static int setPoint(CommandContext<FabricClientCommandSource> context, BlockCorner corner) {
        FabricClientCommandSource source = context.getSource();
        String name = StringArgumentType.getString(context, "point");
        Matcher matcher = POINT_PATTERN.matcher(name);
        if (!matcher.matches()) {
            source.sendError(Component.translatable("supernuker.command.unknown_point", name));
            return 0;
        }
        int point = Integer.parseInt(matcher.group(1));
        int index = (point + 1) / 2;
        List<NukeCube> cubes = ConfigManager.get().cubes;
        if (index > cubes.size() + 1) {
            source.sendError(Component.translatable("supernuker.command.point_gap", cubes.size() * 2 + 1));
            return 0;
        }
        if (index > cubes.size()) {
            cubes.add(new NukeCube());
        }
        NukeCube cube = cubes.get(index - 1);
        if (point % 2 == 1) {
            cube.first = corner;
            cube.second = null;
        } else {
            cube.second = corner;
        }
        SuperNukerClient.engine().reset();
        saved(source, Component.translatable("supernuker.command.corner_set", index, corner.x(), corner.y(), corner.z()));
        if (!cube.isComplete()) {
            source.sendFeedback(Component.translatable("supernuker.command.point_missing",
                    cube.first == null ? index * 2 - 1 : index * 2));
        }
        return 1;
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> cubeCommands() {
        return ClientCommands.literal("cube")
                .then(ClientCommands.literal("add").executes(context -> {
                    NukerConfig config = ConfigManager.get();
                    config.cubes.add(new NukeCube());
                    saved(context.getSource(), Component.translatable("supernuker.command.cube_added", config.cubes.size()));
                    return 1;
                }))
                .then(ClientCommands.literal("list").executes(context -> {
                    listCubes(context.getSource());
                    return 1;
                }))
                .then(ClientCommands.literal("remove")
                        .then(ClientCommands.argument("index", IntegerArgumentType.integer(1)).executes(context -> {
                            int index = IntegerArgumentType.getInteger(context, "index");
                            if (cube(context.getSource(), index) == null) {
                                return 0;
                            }
                            ConfigManager.get().cubes.remove(index - 1);
                            SuperNukerClient.engine().reset();
                            saved(context.getSource(), Component.translatable("supernuker.command.cube_removed", index));
                            return 1;
                        })))
                .then(cornerCommand("pos1", (cube, corner) -> cube.first = corner))
                .then(cornerCommand("pos2", (cube, corner) -> cube.second = corner));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> cornerCommand(String name, BiConsumer<NukeCube, BlockCorner> setter) {
        RequiredArgumentBuilder<FabricClientCommandSource, Integer> index = ClientCommands.argument("index", IntegerArgumentType.integer(1));
        index.executes(context -> {
            BlockPos pos = context.getSource().getClient().player.blockPosition();
            return setCorner(context.getSource(), IntegerArgumentType.getInteger(context, "index"),
                    new BlockCorner(pos.getX(), pos.getY(), pos.getZ()), setter);
        });
        index.then(ClientCommands.argument("x", IntegerArgumentType.integer())
                .then(ClientCommands.argument("y", IntegerArgumentType.integer())
                        .then(ClientCommands.argument("z", IntegerArgumentType.integer()).executes(context -> setCorner(
                                context.getSource(),
                                IntegerArgumentType.getInteger(context, "index"),
                                new BlockCorner(
                                        IntegerArgumentType.getInteger(context, "x"),
                                        IntegerArgumentType.getInteger(context, "y"),
                                        IntegerArgumentType.getInteger(context, "z")),
                                setter)))));
        return ClientCommands.literal(name).then(index);
    }

    private static int setCorner(FabricClientCommandSource source, int index, BlockCorner corner, BiConsumer<NukeCube, BlockCorner> setter) {
        NukeCube cube = cube(source, index);
        if (cube == null) {
            return 0;
        }
        setter.accept(cube, corner);
        SuperNukerClient.engine().reset();
        saved(source, Component.translatable("supernuker.command.corner_set", index, corner.x(), corner.y(), corner.z()));
        return 1;
    }

    private static NukeCube cube(FabricClientCommandSource source, int index) {
        NukerConfig config = ConfigManager.get();
        if (index > config.cubes.size()) {
            source.sendError(Component.translatable("supernuker.command.no_cube", index));
            return null;
        }
        return config.cubes.get(index - 1);
    }

    private static void listCubes(FabricClientCommandSource source) {
        NukerConfig config = ConfigManager.get();
        if (config.cubes.isEmpty()) {
            source.sendFeedback(Component.translatable("supernuker.screen.no_cubes"));
            return;
        }
        for (int i = 0; i < config.cubes.size(); i++) {
            NukeCube cube = config.cubes.get(i);
            source.sendFeedback(Component.translatable("supernuker.command.cube_entry", i + 1, format(cube.first), format(cube.second)));
        }
    }

    private static String format(BlockCorner corner) {
        return corner == null ? "-" : corner.x() + " " + corner.y() + " " + corner.z();
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> listCommands() {
        LiteralArgumentBuilder<FabricClientCommandSource> mode = ClientCommands.literal("mode");
        for (ListMode value : ListMode.values()) {
            mode.then(choice(value.name(), config -> config.listMode = value));
        }
        return ClientCommands.literal("list")
                .then(mode)
                .then(blockCommand("add", true))
                .then(blockCommand("remove", false))
                .then(ClientCommands.literal("clear").executes(context -> {
                    ConfigManager.get().activeList().clear();
                    SuperNukerClient.engine().reset();
                    saved(context.getSource(), Component.translatable("supernuker.command.list_cleared"));
                    return 1;
                }))
                .then(ClientCommands.literal("show").executes(context -> {
                    NukerConfig config = ConfigManager.get();
                    context.getSource().sendFeedback(Component.translatable("supernuker.command.list_show",
                            config.listMode.label(), String.join(", ", config.activeList())));
                    return 1;
                }));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> blockCommand(String name, boolean add) {
        return ClientCommands.literal(name)
                .then(ClientCommands.argument("block", IdentifierArgument.id())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(BuiltInRegistries.BLOCK.keySet(), builder))
                        .executes(context -> {
                            Identifier id = context.getArgument("block", Identifier.class);
                            if (add && !BuiltInRegistries.BLOCK.containsKey(id)) {
                                context.getSource().sendError(Component.translatable("supernuker.command.unknown_block", id.toString()));
                                return 0;
                            }
                            if (add) {
                                ConfigManager.get().activeList().add(id.toString());
                            } else {
                                ConfigManager.get().activeList().remove(id.toString());
                            }
                            SuperNukerClient.engine().reset();
                            saved(context.getSource(), Component.translatable(
                                    add ? "supernuker.command.block_added" : "supernuker.command.block_removed", id.toString()));
                            return 1;
                        }));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> setCommands() {
        LiteralArgumentBuilder<FabricClientCommandSource> order = ClientCommands.literal("order");
        for (OrderMode value : OrderMode.values()) {
            order.then(choice(value.name(), config -> config.order = value));
        }
        LiteralArgumentBuilder<FabricClientCommandSource> action = ClientCommands.literal("action");
        for (BreakAction value : BreakAction.values()) {
            action.then(choice(value.name(), config -> config.action = value));
        }
        LiteralArgumentBuilder<FabricClientCommandSource> direction = ClientCommands.literal("direction");
        for (BreakDirection value : BreakDirection.values()) {
            direction.then(choice(value.name(), config -> config.direction = value));
        }
        LiteralArgumentBuilder<FabricClientCommandSource> noSwing = ClientCommands.literal("noswing");
        for (NoSwingMode value : NoSwingMode.values()) {
            noSwing.then(choice(value.name(), config -> config.noSwing = value));
        }
        noSwing.then(ClientCommands.argument("value", BoolArgumentType.bool()).executes(context -> {
            boolean value = BoolArgumentType.getBool(context, "value");
            apply(context.getSource(), config -> config.noSwingEnabled = value);
            return 1;
        }));
        return ClientCommands.literal("set")
                .then(order)
                .then(action)
                .then(direction)
                .then(noSwing)
                .then(number("period", NukerConfig.MAX_PERIOD, NukerConfig::setPeriod))
                .then(number("blocks", NukerConfig.MAX_BLOCKS_PER_PERIOD, NukerConfig::setBlocksPerPeriod))
                .then(number("chance", 0, 100, NukerConfig::setChancePercent))
                .then(number("chanceblocks", NukerConfig.MAX_BLOCKS_PER_PERIOD, NukerConfig::setChanceBlocksPerPeriod))
                .then(flag("boost", (config, value) -> config.boostEnabled = value))
                .then(number("boostinterval", NukerConfig.MAX_BOOST_SECONDS, NukerConfig::setBoostIntervalSeconds))
                .then(number("boostduration", NukerConfig.MAX_BOOST_SECONDS, NukerConfig::setBoostDurationSeconds))
                .then(number("boostblocks", NukerConfig.MAX_BLOCKS_PER_PERIOD, NukerConfig::setBoostBlocksPerPeriod))
                .then(ClientCommands.literal("timer")
                        .then(ClientCommands.argument("value", DoubleArgumentType.doubleArg(1.0, 2.0)).executes(context -> {
                            double value = DoubleArgumentType.getDouble(context, "value");
                            apply(context.getSource(), config -> config.setTimer(value));
                            return 1;
                        })))
                .then(flag("includeair", (config, value) -> config.includeAir = value))
                .then(flag("hold", (config, value) -> config.holdToActivate = value))
                .then(flag("message", (config, value) -> config.brokenBlocksMessage = value))
                .then(flag("feedback", (config, value) -> config.chatFeedback = value))
                .then(flag("hud", (config, value) -> config.hud = value));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> choice(String name, Consumer<NukerConfig> change) {
        return ClientCommands.literal(name.toLowerCase(Locale.ROOT)).executes(context -> {
            apply(context.getSource(), change);
            return 1;
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> number(String name, int max, BiConsumer<NukerConfig, Integer> setter) {
        return number(name, 1, max, setter);
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> number(String name, int min, int max, BiConsumer<NukerConfig, Integer> setter) {
        return ClientCommands.literal(name)
                .then(ClientCommands.argument("value", IntegerArgumentType.integer(min, max)).executes(context -> {
                    int value = IntegerArgumentType.getInteger(context, "value");
                    apply(context.getSource(), config -> setter.accept(config, value));
                    return 1;
                }));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> flag(String name, BiConsumer<NukerConfig, Boolean> setter) {
        return ClientCommands.literal(name)
                .then(ClientCommands.argument("value", BoolArgumentType.bool()).executes(context -> {
                    boolean value = BoolArgumentType.getBool(context, "value");
                    apply(context.getSource(), config -> setter.accept(config, value));
                    return 1;
                }));
    }

    private static void apply(FabricClientCommandSource source, Consumer<NukerConfig> change) {
        change.accept(ConfigManager.get());
        SuperNukerClient.engine().reset();
        saved(source, Component.translatable("supernuker.command.updated"));
    }

    private static void saved(FabricClientCommandSource source, Component message) {
        if (ConfigManager.save()) {
            source.sendFeedback(message);
        } else {
            source.sendError(Component.translatable("supernuker.command.save_failed"));
        }
    }

    private static void status(FabricClientCommandSource source) {
        NukerConfig config = ConfigManager.get();
        source.sendFeedback(Component.translatable("supernuker.command.status",
                Component.translatable(SuperNukerClient.engine().isEnabled() ? "options.on" : "options.off"),
                config.order.label(), config.period, config.blocksPerPeriod,
                config.action.label(), config.direction.label(), config.listMode.label(), config.cubes.size()));
    }
}