package com.oalgocraft.core.mixin;

import com.oalgocraft.core.rules.AgeLock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Shadow public abstract ItemStack getCarried();

    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void oalgocraft$blockLockedContainerTransfers(int slotId, int button, ContainerInput clickType, Player player, CallbackInfo ci) {
        // Dropping a locked stack is safe; it remains on the ground until progression catches up.
        if (slotId == -999) return;
        if (AgeLock.isLocked(player, getCarried())) {
            ci.cancel();
            return;
        }
        AbstractContainerMenu self = (AbstractContainerMenu) (Object) this;
        if (slotId >= 0 && slotId < self.slots.size() && AgeLock.isLocked(player, self.slots.get(slotId).getItem())) {
            ci.cancel();
        }
    }
}
