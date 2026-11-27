package me.kctops6.usefulvillagers.ai;

import me.kctops6.usefulvillagers.config.PvConfig;
import me.kctops6.usefulvillagers.util.VillagerNavigationUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.world.entity.schedule.Activity;

import java.util.EnumSet;
import java.util.List;

public class ShepherdWorkGoal extends Goal {
    private final Villager villager;
    private int cooldown = 0;

    public ShepherdWorkGoal(Villager villager) {
        this.villager = villager;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!villager.level().isDay()) return false;
        if (villager.getBrain().isActive(Activity.REST)) return false;
        if (villager.level().isClientSide()) return false;
        if (villager.getVillagerData().getProfession() != VillagerProfession.SHEPHERD) return false;

        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        cooldown = 20;
    }

    @Override
    public void tick() {
        boolean performedAction = tryShearingSheep();
        if (!performedAction) performedAction = depositWool();
        if (!performedAction) VillagerNavigationUtils.goToWorkstation(villager);
    }

    private boolean tryShearingSheep() {
        if (PvConfig.SHEPHERD_NEEDS_SHEARS.get() && villager.getInventory().countItem(Items.SHEARS) <= 0) return false;
        ServerLevel level = (ServerLevel) villager.level();
        BlockPos workPos = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(GlobalPos::pos).orElse(null);
        if (workPos == null) return false;
        int range = PvConfig.HARVEST_RANGE.get();
        AABB area = new AABB(workPos).inflate(range);
        List<Sheep> sheepList = level.getEntitiesOfClass(Sheep.class, area, sheep -> sheep.readyForShearing() && !sheep.isBaby());
        if (!sheepList.isEmpty()) {
            Sheep target = sheepList.get(0);
            if (moveAndAction(target.blockPosition())) {
                villager.swing(InteractionHand.MAIN_HAND);
                List<ItemStack> drops = target.onSheared(null, ItemStack.EMPTY, level, target.blockPosition(), 0);
                for (ItemStack stack : drops) {
                    ItemStack leftover = villager.getInventory().addItem(stack);
                    if (!leftover.isEmpty()) target.spawnAtLocation(leftover);
                }
                if (PvConfig.SHEPHERD_NEEDS_SHEARS.get()) damageShears();
            }
            return true;
        }
        return false;
    }

    private void damageShears() {
        SimpleContainer inv = villager.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.is(Items.SHEARS)) {
                stack.setDamageValue(stack.getDamageValue() + 1);
                if (stack.getDamageValue() >= stack.getMaxDamage()) stack.shrink(1);
                break;
            }
        }
    }

    private boolean depositWool() {
        ServerLevel level = (ServerLevel) villager.level();
        SimpleContainer inv = villager.getInventory();
        boolean hasWool = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).is(ItemTags.WOOL)) {
                hasWool = true;
                break;
            }
        }
        if (!hasWool) return false;
        BlockPos workPos = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(GlobalPos::pos).orElse(null);
        if (workPos == null) return false;

        for (BlockPos pos : BlockPos.betweenClosed(workPos.offset(-3, -1, -3), workPos.offset(3, 1, 3))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                final boolean[] deposited = {false};
                be.getCapability(ForgeCapabilities.ITEM_HANDLER).ifPresent(handler -> {
                    if (!moveAndAction(pos)) {
                        deposited[0] = true;
                        return;
                    }
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        ItemStack stack = inv.getItem(i);
                        if (!stack.isEmpty() && stack.is(ItemTags.WOOL)) {
                            ItemStack leftover = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
                            stack.setCount(leftover.getCount());
                        }
                    }
                    villager.swing(InteractionHand.MAIN_HAND);
                    deposited[0] = true;
                });
                if (deposited[0]) return true;
            }
        }
        return false;
    }

    private boolean moveAndAction(BlockPos target) {
        return VillagerNavigationUtils.moveToOrInteract(villager, target, PvConfig.SHEPHERD_REACH.get());
    }
}