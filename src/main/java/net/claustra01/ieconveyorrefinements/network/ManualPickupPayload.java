package net.claustra01.ieconveyorrefinements.network;

import net.claustra01.ieconveyorrefinements.IEConveyorRefinements;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPicker;
import net.claustra01.ieconveyorrefinements.conveyor.BeltContact;
import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.claustra01.ieconveyorrefinements.pickup.ManualPickupPermit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public record ManualPickupPayload(int entityId) {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(IEConveyorRefinements.MOD_ID, "manual_pickup"),
            () -> "1", "1"::equals, "1"::equals
    );

    public static void register() {
        CHANNEL.messageBuilder(ManualPickupPayload.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((payload, buffer) -> buffer.writeVarInt(payload.entityId()))
                .decoder(buffer -> new ManualPickupPayload(buffer.readVarInt()))
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.get().getSender();
                    if (player != null) {
                        tryPickup(player, payload.entityId());
                    }
                })
                .add();
    }

    public static boolean tryPickup(ServerPlayer player, int entityId) {
        if (player.isSpectator() || !player.isAlive() || !player.getMainHandItem().isEmpty()) {
            return false;
        }
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof ItemEntity item) || !item.isAlive()) {
            return false;
        }
        if (!player.canReach(item, 0.0)) {
            return false;
        }
        BeltContact contact = BeltSurfaces.find(player.level(), item).orElse(null);
        if (contact == null) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.getEntityReach()));
        if (!BeltItemPicker.isVisible(player.level(), player, item, contact, eye, end)) {
            return false;
        }
        int before = item.getItem().getCount();
        ManualPickupPermit.run(player, item, () -> item.playerTouch(player));
        return !item.isAlive() || item.getItem().getCount() < before;
    }
}
