package com.example.sortkey.forge;

import com.example.sortkey.common.SortKey;
import com.example.sortkey.common.SortConfig;
import com.example.sortkey.common.SortMode;
import com.example.sortkey.common.SortPlanner;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Forge client adapter. Sorts the active container with acknowledged vanilla clicks. */
@Mod.EventBusSubscriber(modid = "sortkey", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientEvents {
    private static final int ACK_TIMEOUT_TICKS = 100;
    private static KeyMapping sortKey;
    private static KeyMapping configKey;
    private static PendingSort pending;

    private ClientEvents() {}

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        sortKey = new KeyMapping("key.sortkey.sort_inventory", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R, "category.sortkey.controls");
        event.register(sortKey);
        configKey = new KeyMapping("key.sortkey.open_config", InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_O, "category.sortkey.controls");
        event.register(configKey);
    }

    @Mod.EventBusSubscriber(modid = "sortkey", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ClientTickHandler {
        private ClientTickHandler() {}

        @SubscribeEvent
        public static void onScreenKeyPressed(ScreenEvent.KeyPressed.Pre event) {
            if (sortKey == null || !(event.getScreen() instanceof AbstractContainerScreen<?>)) return;
            if (!sortKey.matches(event.getKeyCode(), event.getScanCode())) return;
            start(Minecraft.getInstance());
            event.setCanceled(true);
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END || sortKey == null) return;
            Minecraft client = Minecraft.getInstance();
            while (configKey.consumeClick()) {
                if (client.player != null && !(client.screen instanceof SortConfigScreen))
                    client.setScreen(new SortConfigScreen(client.screen));
            }
            if (pending == null) return;
            if (client.gameMode == null || !isSameContainerScreen(client, pending.menu)) {
                pending = null;
                return;
            }

            int remainingSwaps = pending.sortableSlots.size();
            while (remainingSwaps-- > 0 && prepareNextSwap(pending)) {
                List<Integer> clicks = pending.clickSlots;
                for (int slotId : clicks) {
                    client.gameMode.handleInventoryMouseClick(
                            pending.menu.containerId, slotId, 0, ClickType.PICKUP, client.player);
                }
                if (!pending.menu.getCarried().isEmpty()) {
                    client.gameMode.handleInventoryMouseClick(
                            pending.menu.containerId, clicks.getFirst(), 0, ClickType.PICKUP, client.player);
                    pending = null;
                    return;
                }
                pending.clickSlots = null;
            }
            pending = null;
        }
    }

    private static boolean prepareNextSwap(PendingSort sort) {
        List<SortKey> keys = new ArrayList<>(sort.sortableSlots.size());
        for (int slotId : sort.sortableSlots) {
            Slot slot = sort.menu.getSlot(slotId);
            if (!isSortableSlot(slot, sort.player)) return false;
            keys.add(toSortKey(slot.getItem()));
        }

        List<SortPlanner.Swap> swaps = SortPlanner.plan(keys, sort.mode::compare);
        if (swaps.isEmpty()) return false;
        SortPlanner.Swap swap = swaps.getFirst();
        int left = sort.sortableSlots.get(swap.left());
        int right = sort.sortableSlots.get(swap.right());
        boolean leftEmpty = sort.menu.getSlot(left).getItem().isEmpty();
        boolean rightEmpty = sort.menu.getSlot(right).getItem().isEmpty();
        if (!leftEmpty && !rightEmpty) sort.clickSlots = List.of(left, right, left);
        else if (!leftEmpty) sort.clickSlots = List.of(left, right);
        else if (!rightEmpty) sort.clickSlots = List.of(right, left);
        else return false;
        return true;
    }

    private static void start(Minecraft client) {
        if (pending != null || client.gameMode == null || client.player == null
                || !(client.screen instanceof AbstractContainerScreen<?> screen)) return;

        boolean creativeInventory = screen instanceof CreativeModeInventoryScreen
                && client.player.getAbilities().instabuild;
        AbstractContainerMenu menu = creativeInventory
                ? client.player.inventoryMenu : client.player.containerMenu;
        if ((!creativeInventory && screen.getMenu() != menu) || !menu.getCarried().isEmpty()) return;

        List<Integer> sortableSlots = findSortableSlots(menu, client.player);
        if (sortableSlots.size() < 2) return;
        SortMode mode = SortConfig.load(client.gameDirectory.toPath());
        pending = new PendingSort(menu, client.player, sortableSlots, mode);
    }

    private static boolean isSameContainerScreen(Minecraft client, AbstractContainerMenu menu) {
        boolean creativeInventory = client.screen instanceof CreativeModeInventoryScreen
                && client.player != null && client.player.getAbilities().instabuild;
        return client.player != null && client.screen instanceof AbstractContainerScreen<?> screen
                && client.player.containerMenu == menu
                && (creativeInventory ? menu == client.player.inventoryMenu : screen.getMenu() == menu);
    }
    private static List<Integer> findSortableSlots(AbstractContainerMenu menu, Player player) {
        Map<Container, List<Integer>> groups = new IdentityHashMap<>();
        Inventory playerInventory = player.getInventory();
        List<Integer> playerMainSlots = new ArrayList<>(27);
        for (int id = 0; id < menu.slots.size(); id++) {
            Slot slot = menu.getSlot(id);
            if (!isSortableSlot(slot, player)) continue;
            if (slot.container == playerInventory) {
                if (slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36) playerMainSlots.add(id);
            } else {
                groups.computeIfAbsent(slot.container, ignored -> new ArrayList<>()).add(id);
            }
        }
        if (menu instanceof InventoryMenu) return List.copyOf(playerMainSlots);

        List<Integer> best = List.of();
        for (List<Integer> group : groups.values()) {
            if (group.size() > best.size()) best = group;
        }
        return List.copyOf(best.size() >= 2 ? best : playerMainSlots);
    }

    private static boolean isSortableSlot(Slot slot, Player player) {
        return slot.isActive()
                && slot.mayPlace(ItemStack.EMPTY)
                && (slot.getItem().isEmpty() || slot.mayPickup(player));
    }

    private static SortKey toSortKey(ItemStack stack) {
        if (stack.isEmpty()) return SortKey.emptySlot();
        return new SortKey(false, stack.getHoverName().getString(),
                BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
    }

    private static final class PendingSort {
        private final AbstractContainerMenu menu;
        private final Player player;
        private final List<Integer> sortableSlots;
        private final SortMode mode;
        private List<Integer> clickSlots;

        private PendingSort(AbstractContainerMenu menu, Player player, List<Integer> sortableSlots, SortMode mode) {
            this.menu = menu;
            this.player = player;
            this.sortableSlots = sortableSlots;
            this.mode = mode;
        }
    }
}
