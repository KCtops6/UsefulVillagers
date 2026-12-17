
package me.kctops6.usefulvillagers.network;

import me.kctops6.usefulvillagers.menu.VillagerInventoryMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

public class OpenVillagerInvPacket {
    private final int entityId;
    public OpenVillagerInvPacket(int entityId) {
        this.entityId = entityId;
    }
    public static void encode(OpenVillagerInvPacket msg, FriendlyByteBuf buffer) {
        buffer.writeInt(msg.entityId);
    }
    public static OpenVillagerInvPacket decode(FriendlyByteBuf buffer) {
        return new OpenVillagerInvPacket(buffer.readInt());
    }
    public static void handle(
            OpenVillagerInvPacket msg,
            Supplier<NetworkEvent.Context> ctx
    ) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                Entity target = player.serverLevel().getEntity(msg.entityId);
                if (target instanceof Villager villager
                        && villager.isAlive()
                        && player.distanceToSqr(villager) < 64.0) {
                    NetworkHooks.openScreen(
                            player,
                            new SimpleMenuProvider(
                                    (id, inv, p) -> new VillagerInventoryMenu(
                                            id,
                                            inv,
                                            villager.getInventory(),
                                            villager.getId()
                                    ),
                                    Component.literal("Villager Inventory")
                            ),
                            (buf) -> {
                                buf.writeInt(villager.getId());
                                SimpleContainer container = villager.getInventory();
                                buf.writeInt(container.getContainerSize());
                                for (int i = 0; i < container.getContainerSize(); i++) {
                                    buf.writeItem(container.getItem(i));
                                }
                            }
                    );
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
