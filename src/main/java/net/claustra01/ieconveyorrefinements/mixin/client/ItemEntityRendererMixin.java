package net.claustra01.ieconveyorrefinements.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.claustra01.ieconveyorrefinements.ClientConfig;
import net.claustra01.ieconveyorrefinements.conveyor.BeltContact;
import net.claustra01.ieconveyorrefinements.conveyor.BeltItemPose;
import net.claustra01.ieconveyorrefinements.conveyor.BeltSurfaces;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin extends EntityRenderer<ItemEntity> {
    protected ItemEntityRendererMixin(EntityRendererProvider.Context context) {
        super(context);
    }
    @Shadow
    @Final
    private ItemRenderer itemRenderer;

    @Shadow
    @Final
    private RandomSource random;

    @Shadow
    protected abstract int getRenderAmount(ItemStack stack);

    @Shadow(remap = false)
    public abstract boolean shouldSpreadItems();

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderOnBelt(
            ItemEntity item,
            float yaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffers,
            int packedLight,
            CallbackInfo callback
    ) {
        if (!ClientConfig.BELT_ITEM_VISUALS.get()) {
            return;
        }
        Vec3 interpolated = new Vec3(
                Mth.lerp(partialTick, item.xOld, item.getX()),
                Mth.lerp(partialTick, item.yOld, item.getY()),
                Mth.lerp(partialTick, item.zOld, item.getZ())
        );
        AABB interpolatedBounds = item.getBoundingBox().move(interpolated.subtract(item.position()));
        BeltContact contact = BeltSurfaces.find(item.level(), interpolated, interpolatedBounds).orElse(null);
        if (contact == null) {
            return;
        }

        ItemStack stack = item.getItem();
        BakedModel model = this.itemRenderer.getModel(stack, item.level(), null, item.getId());
        var ground = model.getTransforms().getTransform(ItemDisplayContext.GROUND);
        BeltItemPose pose = BeltItemPose.at(interpolated, contact, model.isGui3d(),
                ground.translation.y(), ground.scale.y());
        Vec3 translation = pose.anchor().subtract(interpolated);
        poseStack.pushPose();
        poseStack.translate(translation.x, translation.y, translation.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(pose.yaw()));
        poseStack.mulPose(Axis.XP.rotationDegrees(pose.pitch()));
        if (!model.isGui3d()) {
            poseStack.translate(0.0, 0.0, ground.translation.y());
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        }
        this.random.setSeed(stack.isEmpty() ? 187 : Item.getId(stack.getItem()) + stack.getDamageValue());
        // In 1.20.1 the vanilla bundle loop is inline in render, not a reusable helper.
        int count = this.getRenderAmount(stack);
        if (!model.isGui3d()) {
            poseStack.translate(0.0, 0.0, -0.09375F * (count - 1) * 0.5F);
        }
        for (int index = 0; index < count; index++) {
            poseStack.pushPose();
            if (index > 0) {
                float spread = model.isGui3d() ? 0.15F : 0.075F;
                float x = (this.random.nextFloat() * 2.0F - 1.0F) * spread;
                float y = (this.random.nextFloat() * 2.0F - 1.0F) * spread;
                float z = model.isGui3d() ? (this.random.nextFloat() * 2.0F - 1.0F) * spread : 0.0F;
                if (this.shouldSpreadItems()) {
                    poseStack.translate(x, y, z);
                }
            }
            this.itemRenderer.render(stack, ItemDisplayContext.GROUND, false, poseStack, buffers,
                    packedLight, OverlayTexture.NO_OVERLAY, model);
            poseStack.popPose();
            if (!model.isGui3d()) {
                poseStack.translate(0.0, 0.0, 0.09375F);
            }
        }
        poseStack.popPose();
        super.render(item, yaw, partialTick, poseStack, buffers, packedLight);
        callback.cancel();
    }
}
