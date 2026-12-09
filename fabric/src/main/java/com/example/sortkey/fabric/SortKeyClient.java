package com.example.sortkey.fabric;

import com.example.sortkey.common.SortKey;
import com.example.sortkey.common.SortConfig;
import com.example.sortkey.common.SortMode;
import com.example.sortkey.common.SortPlanner;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Fabric client adapter. Sorts the active container with acknowledged vanilla clicks. */
public final class SortKeyClient implements ClientModInitializer {
    private static final int ACK_TIMEOUT_TICKS = 100;

    private KeyBinding sortKey;
    private KeyBinding configKey;
    private PendingSort pending;
    @Override
    public void onInitializeClient() {
        sortKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sortkey.sort_inventory", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R,
                "category.sortkey.controls"));
        configKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sortkey.open_config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O,
                "category.sortkey.controls"));
        ClientTickEvents.END_CLIENT_TICK.register(this::onClientTick);
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof HandledScreen<?>) {
                ScreenKeyboardEvents.allowKeyPress(screen).register((current, keyCode, scanCode, modifiers) -> {
                    if (!sortKey.matchesKey(keyCode, scanCode)) return true;
                    start(client);
                    return false;
                });
            }
        });
    }

    private void onClientTick(MinecraftClient client) {
        while (configKey.wasPressed()) {
            if (client.player != null && !(client.currentScreen instanceof SortConfigScreen))
                client.setScreen(new SortConfigScreen(client.currentScreen));
        }
        if (pending == null) return;
        if (client.interactionManager == null || !isSameContainerScreen(client, pending.handler)) {
            pending = null;
            return;
        }

        int remainingSwaps = pending.sortableSlots.size();
        while (remainingSwaps-- > 0 && prepareNextSwap(pending)) {
            List<Integer> clicks = pending.clickSlots;
            for (int slotId : clicks) {
                client.interactionManager.clickSlot(
                        pending.handler.syncId, slotId, 0, SlotActionType.PICKUP, client.player);
            }
            if (!pending.handler.getCursorStack().isEmpty()) {
                client.interactionManager.clickSlot(
                        pending.handler.syncId, clicks.getFirst(), 0, SlotActionType.PICKUP, client.player);
                pending = null;
                return;
            }
            pending.clickSlots = null;
        }
        pending = null;
    }

    private boolean prepareNextSwap(PendingSort sort) {
        List<SortKey> keys = new ArrayList<>(sort.sortableSlots.size());
        for (int slotId : sort.sortableSlots) {
            Slot slot = sort.handler.getSlot(slotId);
            if (!isSortableSlot(slot, sort.player)) return false;
            keys.add(toSortKey(slot.getStack()));
        }

        List<SortPlanner.Swap> swaps = SortPlanner.plan(keys, sort.mode::compare);
        if (swaps.isEmpty()) return false;
        SortPlanner.Swap swap = swaps.getFirst();
        int left = sort.sortableSlots.get(swap.left());
        int right = sort.sortableSlots.get(swap.right());
        boolean leftEmpty = sort.handler.getSlot(left).getStack().isEmpty();
        boolean rightEmpty = sort.handler.getSlot(right).getStack().isEmpty();
        if (!leftEmpty && !rightEmpty) sort.clickSlots = List.of(left, right, left);
        else if (!leftEmpty) sort.clickSlots = List.of(left, right);
        else if (!rightEmpty) sort.clickSlots = List.of(right, left);
        else return false;
        return true;
    }

    private void start(MinecraftClient client) {
        if (pending != null || client.interactionManager == null || client.player == null
                || !(client.currentScreen instanceof HandledScreen<?> screen)) return;

        boolean creativeInventory = screen instanceof CreativeInventoryScreen
                && client.player.getAbilities().creativeMode;
        ScreenHandler handler = creativeInventory
                ? client.player.playerScreenHandler : client.player.currentScreenHandler;
        if (handler == null || (!creativeInventory && screen.getScreenHandler() != handler)
                || !handler.getCursorStack().isEmpty()) return;

        List<Integer> sortableSlots = findSortableSlots(handler, client.player);
        if (sortableSlots.size() < 2) return;
        SortMode mode = SortConfig.load(client.runDirectory.toPath());
        pending = new PendingSort(handler, client.player, sortableSlots, mode);
    }

    private boolean isSameContainerScreen(MinecraftClient client, ScreenHandler handler) {
        boolean creativeInventory = client.currentScreen instanceof CreativeInventoryScreen
                && client.player != null && client.player.getAbilities().creativeMode;
        return client.player != null && client.currentScreen instanceof HandledScreen<?> screen
                && client.player.currentScreenHandler == handler
                && (creativeInventory ? handler == client.player.playerScreenHandler : screen.getScreenHandler() == handler);
    }
    private List<Integer> findSortableSlots(ScreenHandler handler, PlayerEntity player) {
        Map<Inventory, List<Integer>> groups = new IdentityHashMap<>();
        PlayerInventory playerInventory = player.getInventory();
        List<Integer> playerMainSlots = new ArrayList<>(27);
        for (int id = 0; id < handler.slots.size(); id++) {
            Slot slot = handler.getSlot(id);
            if (!isSortableSlot(slot, player)) continue;
            if (slot.inventory == playerInventory) {
                if (slot.getIndex() >= 9 && slot.getIndex() < 36) playerMainSlots.add(id);
            } else {
                groups.computeIfAbsent(slot.inventory, ignored -> new ArrayList<>()).add(id);
            }
        }
        if (handler instanceof PlayerScreenHandler) return List.copyOf(playerMainSlots);

        List<Integer> best = List.of();
        for (List<Integer> group : groups.values()) {
            if (group.size() > best.size()) best = group;
        }
        return List.copyOf(best.size() >= 2 ? best : playerMainSlots);
    }

    private boolean isSortableSlot(Slot slot, PlayerEntity player) {
        return slot.isEnabled()
                && slot.canInsert(ItemStack.EMPTY)
                && (slot.getStack().isEmpty() || slot.canTakeItems(player));
    }

    private static SortKey toSortKey(ItemStack stack) {
        if (stack.isEmpty()) return SortKey.emptySlot();
        return new SortKey(false, stack.getName().getString(),
                Registries.ITEM.getId(stack.getItem()).toString(), stack.getCount());
    }
    private static final class PendingSort {
        private final ScreenHandler handler;
        private final PlayerEntity player;
        private final List<Integer> sortableSlots;
        private final SortMode mode;
        private List<Integer> clickSlots;

        private PendingSort(ScreenHandler handler, PlayerEntity player, List<Integer> sortableSlots, SortMode mode) {
            this.handler = handler;
            this.player = player;
            this.sortableSlots = sortableSlots;
            this.mode = mode;
        }
    }
}
