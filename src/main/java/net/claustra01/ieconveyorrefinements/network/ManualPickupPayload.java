package net.claustra01.ieconveyorrefinements.network;

import net.claustra01.ieconveyorrefinements.IEConveyorRefinements;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPicker;
import net.claustra01.ieconveyorrefinements.conveyor.BeltContact;
import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.claustra01.ieconveyorrefinements.pickup.ManualPickupPermit;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ManualPickupPayload(int entityId) implements CustomPacketPayload {
    public static final Type<ManualPickupPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(IEConveyorRefinements.MOD_ID, "manual_pickup")
    );
    public static final StreamCodec<RegistryFriendlyByteBuf, ManualPickupPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            ManualPickupPayload::entityId,
            ManualPickupPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ManualPickupPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            tryPickup(player, payload.entityId());
        }
    }

    public static boolean tryPickup(ServerPlayer player, int entityId) {
        if (player.isSpectator() || !player.isAlive() || !player.getMainHandItem().isEmpty()) {
            return false;
        }
        Entity entity = player.level().getEntity(entityId);
        if (!(entity instanceof ItemEntity item) || !item.isAlive()) {
            return false;
        }
        if (!player.canInteractWithEntity(item, 0.0)) {
            return false;
        }
        BeltContact contact = BeltSurfaces.find(player.level(), item).orElse(null);
        if (contact == null) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.entityInteractionRange()));
        if (!BeltItemPicker.isVisible(player.level(), player, item, contact, eye, end)) {
            return false;
        }
        int before = item.getItem().getCount();
        ManualPickupPermit.run(player, item, () -> item.playerTouch(player));
        return !item.isAlive() || item.getItem().getCount() < before;
    }
}
