package com.supernuker.client.screen;

import com.supernuker.client.SuperNukerClient;
import com.supernuker.client.config.BlockCorner;
import com.supernuker.client.config.BreakAction;
import com.supernuker.client.config.BreakDirection;
import com.supernuker.client.config.ConfigManager;
import com.supernuker.client.config.ListMode;
import com.supernuker.client.config.NoSwingMode;
import com.supernuker.client.config.NukeCube;
import com.supernuker.client.config.NukerConfig;
import com.supernuker.client.config.NukerMode;
import com.supernuker.client.config.OrderMode;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.DropdownComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Color;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class NukerScreen extends BaseOwoScreen<FlowLayout> {
    private static final int CARD_WIDTH = 340;
    private static final int CONTROL_WIDTH = 160;
    private static final int ACCENT = 0xFF7A59;
    private static final int MUTED = 0xA8B0BC;

    private FlowLayout rootLayout;
    private FlowLayout cubeList;
    private FlowLayout blockList;
    private LabelComponent blockListTitle;
    private LabelComponent status;

    public NukerScreen() {
        super(Component.translatable("supernuker.screen.title"));
    }

    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, UIContainers::verticalFlow);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        ConfigManager.save();
        SuperNukerClient.engine().reset();
        super.removed();
    }

    @Override
    protected void build(FlowLayout root) {
        rootLayout = root;
        root.surface(Surface.VANILLA_TRANSLUCENT);
        root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);

        FlowLayout body = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content());
        body.gap(4);
        body.margins(Insets.right(5));
        buildSettings(body);
        buildCubes(body);
        buildBlocks(body);

        ScrollContainer<FlowLayout> scroll = UIContainers.verticalScroll(Sizing.fill(100), Sizing.expand(), body);
        scroll.scrollbarThiccness(3);
        scroll.scrollbar(ScrollContainer.Scrollbar.vanillaFlat());

        status = UIComponents.label(Component.empty());
        status.color(Color.ofRgb(MUTED));
        status.horizontalSizing(Sizing.expand());

        FlowLayout footer = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
        footer.gap(4);
        footer.verticalAlignment(VerticalAlignment.CENTER);
        footer.child(status);
        footer.child(UIComponents.button(Component.translatable("supernuker.screen.save"), button -> status.text(
                Component.translatable(ConfigManager.save() ? "supernuker.screen.saved" : "supernuker.command.save_failed"))));
        footer.child(UIComponents.button(Component.translatable("gui.done"), button -> onClose()));

        FlowLayout card = UIContainers.verticalFlow(Sizing.fixed(CARD_WIDTH), Sizing.fill(92));
        card.padding(Insets.of(8));
        card.gap(6);
        card.surface(Surface.DARK_PANEL);
        card.child(heading(title));
        card.child(scroll);
        card.child(footer);
        root.child(card);
    }

    private void buildSettings(FlowLayout body) {
        NukerConfig config = ConfigManager.get();
        body.child(heading(Component.translatable("supernuker.screen.settings")));
        body.child(cycle("supernuker.option.mode", NukerMode.values(), () -> config.mode, NukerMode::label, value -> config.mode = value));
        body.child(cycle("supernuker.option.order", OrderMode.values(), () -> config.order, OrderMode::label, value -> config.order = value));
        body.child(dropdown("supernuker.option.action", BreakAction.values(), config.action, BreakAction::label, value -> config.action = value));
        body.child(dropdown("supernuker.option.direction", BreakDirection.values(), config.direction, BreakDirection::label, value -> config.direction = value));
        body.child(stepper("supernuker.option.period", () -> config.period, config::setPeriod));
        body.child(toggle("supernuker.option.no_swing_enabled", config.noSwingEnabled, value -> config.noSwingEnabled = value));
        body.child(cycle("supernuker.option.no_swing", NoSwingMode.values(), () -> config.noSwing, NoSwingMode::label, value -> config.noSwing = value));
        body.child(stepper("supernuker.option.blocks", () -> config.blocksPerPeriod, config::setBlocksPerPeriod));
        body.child(stepper("supernuker.option.chance_percent", () -> config.chancePercent, config::setChancePercent));
        body.child(stepper("supernuker.option.chance_blocks", () -> config.chanceBlocksPerPeriod, config::setChanceBlocksPerPeriod));
        body.child(stepper("supernuker.option.timer", () -> (int) Math.round(config.timer * 10),
                value -> config.setTimer(value / 10.0), value -> (value / 10) + "." + (value % 10)));
        body.child(toggle("supernuker.option.boost", config.boostEnabled, value -> config.boostEnabled = value));
        body.child(stepper("supernuker.option.boost_interval", () -> config.boostIntervalSeconds, config::setBoostIntervalSeconds));
        body.child(stepper("supernuker.option.boost_duration", () -> config.boostDurationSeconds, config::setBoostDurationSeconds));
        body.child(stepper("supernuker.option.boost_blocks", () -> config.boostBlocksPerPeriod, config::setBoostBlocksPerPeriod));
        body.child(toggle("supernuker.option.include_air", config.includeAir, value -> config.includeAir = value));
        body.child(toggle("supernuker.option.hold", config.holdToActivate, value -> config.holdToActivate = value));
        body.child(toggle("supernuker.option.broken_message", config.brokenBlocksMessage, value -> config.brokenBlocksMessage = value));
        body.child(toggle("supernuker.option.chat_feedback", config.chatFeedback, value -> config.chatFeedback = value));
        body.child(toggle("supernuker.option.hud", config.hud, value -> config.hud = value));
    }

    private void buildCubes(FlowLayout body) {
        body.child(heading(Component.translatable("supernuker.screen.cubes")));
        cubeList = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content());
        cubeList.gap(4);
        body.child(cubeList);
        body.child(UIComponents.button(Component.translatable("supernuker.screen.add_cube"), button -> {
            ConfigManager.get().cubes.add(new NukeCube());
            refreshCubes();
        }));
        refreshCubes();
    }

    private void refreshCubes() {
        cubeList.clearChildren();
        List<NukeCube> cubes = ConfigManager.get().cubes;
        if (cubes.isEmpty()) {
            cubeList.child(muted(Component.translatable("supernuker.screen.no_cubes")));
            return;
        }
        for (int i = 0; i < cubes.size(); i++) {
            cubeList.child(cubePanel(i, cubes.get(i)));
        }
    }

    private FlowLayout cubePanel(int index, NukeCube cube) {
        LabelComponent name = UIComponents.label(Component.translatable("supernuker.screen.cube", index + 1));
        name.horizontalSizing(Sizing.expand());

        FlowLayout header = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
        header.verticalAlignment(VerticalAlignment.CENTER);
        header.child(name);
        header.child(UIComponents.button(Component.translatable("supernuker.screen.remove"), button -> {
            ConfigManager.get().cubes.remove(cube);
            refreshCubes();
        }));

        FlowLayout panel = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content());
        panel.gap(4);
        panel.padding(Insets.of(6));
        panel.surface(Surface.flat(0x66000000).and(Surface.outline(0xFF4A505C)));
        panel.child(header);
        panel.child(cornerRow("supernuker.screen.first", cube.first, corner -> cube.first = corner));
        panel.child(cornerRow("supernuker.screen.second", cube.second, corner -> cube.second = corner));
        return panel;
    }

    private FlowLayout cornerRow(String key, BlockCorner initial, Consumer<BlockCorner> setter) {
        LabelComponent label = muted(Component.translatable(key));
        label.horizontalSizing(Sizing.fixed(44));

        List<TextBoxComponent> boxes = new ArrayList<>();
        for (int axis = 0; axis < 3; axis++) {
            TextBoxComponent box = UIComponents.textBox(Sizing.fixed(48));
            box.setMaxLength(9);
            box.setFilter(value -> value.matches("-?\\d{0,8}"));
            boxes.add(box);
        }
        if (initial != null) {
            fill(boxes, initial.x(), initial.y(), initial.z());
        }
        for (TextBoxComponent box : boxes) {
            box.onChanged().subscribe(value -> readCorner(boxes, setter));
        }

        ButtonComponent here = UIComponents.button(Component.translatable("supernuker.screen.here"), button -> {
            if (minecraft.player == null) {
                return;
            }
            BlockPos pos = minecraft.player.blockPosition();
            fill(boxes, pos.getX(), pos.getY(), pos.getZ());
            setter.accept(new BlockCorner(pos.getX(), pos.getY(), pos.getZ()));
        });
        here.horizontalSizing(Sizing.expand());

        FlowLayout row = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
        row.gap(4);
        row.verticalAlignment(VerticalAlignment.CENTER);
        row.child(label);
        boxes.forEach(row::child);
        row.child(here);
        return row;
    }

    private static void fill(List<TextBoxComponent> boxes, int x, int y, int z) {
        boxes.get(0).text(Integer.toString(x));
        boxes.get(1).text(Integer.toString(y));
        boxes.get(2).text(Integer.toString(z));
    }

    private static void readCorner(List<TextBoxComponent> boxes, Consumer<BlockCorner> setter) {
        try {
            setter.accept(new BlockCorner(
                    Integer.parseInt(boxes.get(0).getValue()),
                    Integer.parseInt(boxes.get(1).getValue()),
                    Integer.parseInt(boxes.get(2).getValue())));
        } catch (NumberFormatException ignored) {
            return;
        }
    }

    private void buildBlocks(FlowLayout body) {
        NukerConfig config = ConfigManager.get();
        body.child(heading(Component.translatable("supernuker.screen.blocks")));
        body.child(cycle("supernuker.option.list_mode", ListMode.values(), () -> config.listMode, ListMode::label, value -> {
            config.listMode = value;
            refreshBlocks();
        }));

        TextBoxComponent input = UIComponents.textBox(Sizing.expand());
        input.setMaxLength(128);
        input.setHint(Component.literal("minecraft:stone"));

        FlowLayout row = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
        row.gap(4);
        row.verticalAlignment(VerticalAlignment.CENTER);
        row.child(input);
        row.child(UIComponents.button(Component.translatable("supernuker.screen.add"), button -> {
            if (addBlock(Identifier.tryParse(input.getValue().trim()))) {
                input.text("");
            }
        }));
        row.child(UIComponents.button(Component.translatable("supernuker.screen.add_target"), button -> addTargetedBlock()));
        body.child(row);

        blockListTitle = muted(Component.empty());
        body.child(blockListTitle);
        blockList = UIContainers.verticalFlow(Sizing.fill(100), Sizing.content());
        blockList.gap(2);
        body.child(blockList);
        refreshBlocks();
    }

    private boolean addBlock(Identifier id) {
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            status.text(Component.translatable("supernuker.command.unknown_block", id == null ? "?" : id.toString()));
            return false;
        }
        ConfigManager.get().activeList().add(id.toString());
        status.text(Component.empty());
        refreshBlocks();
        return true;
    }

    private void addTargetedBlock() {
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            addBlock(BuiltInRegistries.BLOCK.getKey(minecraft.level.getBlockState(hit.getBlockPos()).getBlock()));
        } else {
            status.text(Component.translatable("supernuker.screen.no_target"));
        }
    }

    private void refreshBlocks() {
        NukerConfig config = ConfigManager.get();
        blockListTitle.text(Component.translatable("supernuker.screen.list_title", config.listMode.label(), config.activeList().size()));
        blockList.clearChildren();
        for (String id : config.activeList()) {
            LabelComponent name = UIComponents.label(Component.literal(id));
            name.horizontalSizing(Sizing.expand());

            FlowLayout row = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
            row.verticalAlignment(VerticalAlignment.CENTER);
            row.child(name);
            row.child(UIComponents.button(Component.literal("x"), button -> {
                config.activeList().remove(id);
                refreshBlocks();
            }));
            blockList.child(row);
        }
    }

    private LabelComponent heading(Component text) {
        LabelComponent label = UIComponents.label(text);
        label.color(Color.ofRgb(ACCENT));
        label.shadow(true);
        return label;
    }

    private LabelComponent muted(Component text) {
        LabelComponent label = UIComponents.label(text);
        label.color(Color.ofRgb(MUTED));
        return label;
    }

    private FlowLayout optionRow(String key) {
        LabelComponent label = muted(Component.translatable(key));
        label.horizontalSizing(Sizing.expand());

        FlowLayout row = UIContainers.horizontalFlow(Sizing.fill(100), Sizing.content());
        row.gap(4);
        row.verticalAlignment(VerticalAlignment.CENTER);
        row.child(label);
        return row;
    }

    private ButtonComponent control(Component text, Consumer<ButtonComponent> action) {
        ButtonComponent button = UIComponents.button(text, action);
        button.horizontalSizing(Sizing.fixed(CONTROL_WIDTH));
        return button;
    }

    private <T extends Enum<T>> FlowLayout cycle(String key, T[] values, Supplier<T> current,
                                                 Function<T, Component> label, Consumer<T> setter) {
        FlowLayout row = optionRow(key);
        row.child(control(label.apply(current.get()), button -> {
            T next = values[(current.get().ordinal() + 1) % values.length];
            setter.accept(next);
            button.setMessage(label.apply(next));
        }));
        return row;
    }

    private <T extends Enum<T>> FlowLayout dropdown(String key, T[] values, T initial,
                                                    Function<T, Component> label, Consumer<T> setter) {
        FlowLayout row = optionRow(key);
        row.child(control(label.apply(initial), button -> {
            int y = Math.max(0, Math.min(button.y() + button.height(), height - values.length * 14 - 10));
            DropdownComponent.openContextMenu(this, rootLayout, FlowLayout::child, button.x(), y, menu -> {
                for (T value : values) {
                    menu.button(label.apply(value), opened -> {
                        setter.accept(value);
                        button.setMessage(label.apply(value));
                        opened.remove();
                    });
                }
            });
        }));
        return row;
    }

    private FlowLayout toggle(String key, boolean initial, Consumer<Boolean> setter) {
        boolean[] state = {initial};
        FlowLayout row = optionRow(key);
        row.child(control(onOff(initial), button -> {
            state[0] = !state[0];
            setter.accept(state[0]);
            button.setMessage(onOff(state[0]));
        }));
        return row;
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value ? "options.on" : "options.off");
    }

    private FlowLayout stepper(String key, IntSupplier current, IntConsumer setter) {
        return stepper(key, current, setter, Integer::toString);
    }

    private FlowLayout stepper(String key, IntSupplier current, IntConsumer setter, IntFunction<String> format) {
        LabelComponent value = UIComponents.label(Component.literal(format.apply(current.getAsInt())));
        value.horizontalSizing(Sizing.fixed(CONTROL_WIDTH - 48));
        value.horizontalTextAlignment(HorizontalAlignment.CENTER);

        FlowLayout row = optionRow(key);
        row.child(stepButton("-", -1, current, setter, value, format));
        row.child(value);
        row.child(stepButton("+", 1, current, setter, value, format));
        return row;
    }

    private ButtonComponent stepButton(String text, int delta, IntSupplier current, IntConsumer setter, LabelComponent value,
                                       IntFunction<String> format) {
        ButtonComponent button = UIComponents.button(Component.literal(text), pressed -> {
            setter.accept(current.getAsInt() + delta);
            value.text(Component.literal(format.apply(current.getAsInt())));
        });
        button.horizontalSizing(Sizing.fixed(20));
        return button;
    }
}