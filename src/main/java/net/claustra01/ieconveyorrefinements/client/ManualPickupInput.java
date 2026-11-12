package net.claustra01.ieconveyorrefinements.client;

import net.claustra01.ieconveyorrefinements.ClientConfig;
import net.claustra01.ieconveyorrefinements.IEConveyorRefinements;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPicker;
import net.claustra01.ieconveyorrefinements.network.ManualPickupPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = IEConveyorRefinements.MOD_ID, value = Dist.CLIENT)
public final class ManualPickupInput {
    private ManualPickupInput() {
    }

    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || !player.getMainHandItem().isEmpty()) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(player.entityInteractionRange()));
        ItemEntity target = BeltItemPicker.pick(
                minecraft.level,
                player,
                eye,
                end,
                ClientConfig.BELT_ITEM_VISUALS.get(),
                (item, contact) -> {
                    var model = minecraft.getItemRenderer().getModel(item.getItem(), minecraft.level, null, item.getId());
                    var ground = model.getTransforms().getTransform(ItemDisplayContext.GROUND);
                    return net.claustra01.ieconveyorrefinements.conveyor.BeltItemPose.at(
                            item.position(), contact, model.isGui3d(), ground.translation.y(), ground.scale.y());
                }
        ).orElse(null);
        if (target == null) {
            return;
        }
        if (minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() != target) {
            return;
        }
        PacketDistributor.sendToServer(new ManualPickupPayload(target.getId()));
        event.setSwingHand(true);
        event.setCanceled(true);
    }
}
