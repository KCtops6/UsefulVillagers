
package me.kctops6.usefulvillagers.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class VillagerInventoryMenu extends AbstractContainerMenu {
    private final int villagerEntityId;
    private static final double MAX_DISTANCE_SQR = 64.0;

    public VillagerInventoryMenu(
            int containerId,
            Inventory playerInventory,
            Container villagerInv,
            int villagerEntityId
    ) {
        super(ModMenus.VILLAGER_INVENTORY_MENU.get(), containerId);
        this.villagerEntityId = villagerEntityId;
        for (int i = 0; i < 8; i++) {
            this.addSlot(new Slot(villagerInv, i, 17 + i * 18, 20));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 51 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 109));
        }
    }

    /**
     * Handles shift-clicking items between the villager's inventory
     * and the player's inventory.
     */
    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index < 8) {
                if (!this.moveItemStackTo(itemstack1, 8, 44, true)) return ItemStack.EMPTY;
            } else {
                if (!this.moveItemStackTo(itemstack1, 0, 8, false)) return ItemStack.EMPTY;
            }
            if (itemstack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return itemstack;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (this.villagerEntityId < 0) return false;
        Entity entity = player.level().getEntity(this.villagerEntityId);
        if (!(entity instanceof Villager villager)) return false;
        if (!villager.isAlive()) return false;
        return player.distanceToSqr(villager) < MAX_DISTANCE_SQR;
    }
}
