package com.example.dropmenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

public class DropScreen extends Screen {
    private static final int CELL = 20;
    private static final String[] MODES = {"Всё", "Инвентарь", "Сундук"};

    private final Screen parent;
    private final List<Item> filtered = new ArrayList<>();
    private TextFieldWidget search;
    private String query = "";
    private int mode = 0;
    private int scroll = 0;
    private int columns, rows, left, top;

    public DropScreen(Screen parent) {
        super(Text.literal("Что выбросить?"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        columns = Math.max(1, Math.min(12, (width - 40) / CELL));
        rows = Math.max(1, (height - 80) / CELL);
        left = (width - columns * CELL) / 2;
        top = 44;

        search = new TextFieldWidget(textRenderer, width / 2 - 100, 20, 200, 18, Text.literal("Поиск"));
        search.setText(query);
        search.setPlaceholder(Text.literal("Поиск..."));
        search.setChangedListener(value -> {
            query = value;
            scroll = 0;
            filter();
        });
        addDrawableChild(search);
        setInitialFocus(search);

        boolean container = !(client.player.currentScreenHandler instanceof PlayerScreenHandler);
        if (container) {
            addDrawableChild(ButtonWidget.builder(Text.literal("Откуда: " + MODES[mode]), button -> {
                mode = (mode + 1) % MODES.length;
                button.setMessage(Text.literal("Откуда: " + MODES[mode]));
            }).dimensions(width / 2 - 125, height - 26, 120, 20).build());
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), button -> close())
                .dimensions(container ? width / 2 + 5 : width / 2 - 60, height - 26, 120, 20).build());

        filter();
    }

    private void filter() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        filtered.clear();
        for (Item item : Registries.ITEM) {
            if (item == Items.AIR) continue;
            String name = new ItemStack(item).getName().getString().toLowerCase(Locale.ROOT);
            String id = Registries.ITEM.getId(item).toString();
            if (name.contains(q) || id.contains(q)) filtered.add(item);
        }
    }

    private boolean matches(Slot slot, Item item) {
        if (slot instanceof CraftingResultSlot || !slot.getStack().isOf(item)) return false;
        if (!slot.canTakeItems(client.player)) return false;
        if (client.player.currentScreenHandler instanceof PlayerScreenHandler || mode == 0) return true;
        boolean inInventory = slot.inventory instanceof PlayerInventory;
        return mode == 1 ? inInventory : !inInventory;
    }

    private void drop(Item item) {
        ScreenHandler handler = client.player.currentScreenHandler;
        // С предметом на курсоре игра не даёт выбрасывать из слотов
        if (!handler.getCursorStack().isEmpty()) {
            client.player.sendMessage(Text.literal("Сначала положите предмет с курсора"), true);
            close();
            return;
        }
        int total = 0;
        for (Slot slot : handler.slots) {
            if (!matches(slot, item)) continue;
            total += slot.getStack().getCount();
            // button 1 = выбросить весь стак (как Ctrl+Q)
            client.interactionManager.clickSlot(handler.syncId, slot.id, 1, SlotActionType.THROW, client.player);
        }
        client.player.sendMessage(Text.literal(total > 0 ? "Выброшено: " + total : "Таких предметов нет"), true);
        close();
    }

    private Item itemAt(double mouseX, double mouseY) {
        if (mouseX < left || mouseY < top) return null;
        int col = (int) (mouseX - left) / CELL;
        int row = (int) (mouseY - top) / CELL;
        if (col >= columns || row >= rows) return null;
        int index = (row + scroll) * columns + col;
        return index < filtered.size() ? filtered.get(index) : null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 6, 0xFFFFFFFF);

        Item hovered = itemAt(mouseX, mouseY);
        for (int i = scroll * columns; i < filtered.size() && i < (scroll + rows) * columns; i++) {
            Item item = filtered.get(i);
            int x = left + (i % columns) * CELL;
            int y = top + (i / columns - scroll) * CELL;
            // зелёным подсвечены предметы, которые у вас есть
            boolean owned = client.player.currentScreenHandler.slots.stream().anyMatch(s -> matches(s, item));
            int color = item == hovered ? 0x80FFFFFF : owned ? 0x8000AA00 : 0x40000000;
            context.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, color);
            context.drawItem(new ItemStack(item), x + 2, y + 2);
        }
        if (hovered != null) {
            context.drawTooltip(textRenderer, new ItemStack(hovered).getName(), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Item item = itemAt(click.x(), click.y());
        if (item != null && click.button() == 0) {
            drop(item);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int max = Math.max(0, (filtered.size() + columns - 1) / columns - rows);
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical) * 2));
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
