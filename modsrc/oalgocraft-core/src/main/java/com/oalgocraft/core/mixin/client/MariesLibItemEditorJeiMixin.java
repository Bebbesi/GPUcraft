package com.oalgocraft.core.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Marie's Lib 0.1.2-beta.3: {@code ItemEditorJeiPlugin.registerGuiHandlers} registers, in order, a ghost ingredient
 * handler for {@code ItemEditorScreen}, a screen handler for it, a ghost ingredient handler for the item editor
 * overlay on {@code Screen.class}, and a global exclusion handler for that overlay. JEI 19 does not allow the third:
 * {@code GuiHandlerRegistration.addGhostIngredientHandler} checks its class against a blacklist ({@code Screen},
 * {@code InventoryScreen}, {@code CreativeModeInventoryScreen}) and throws "you cannot add a ghost ingredient handler
 * for the following Guis, it would interfere with using JEI", so "Caught an error from mod plugin ...
 * marieslib:item_editor_jei_plugin" is logged on every client start and the exclusion handler is never registered
 * (JEI may then draw over the overlay). That one registration is now skipped (JEI would refuse it anyway); the rest of
 * the method runs. Only drag-and-drop from JEI onto the overlay is lost, which never worked. {@link Pseudo} and
 * {@code require = 0}: does nothing if Marie's Lib is removed or changed. Client-only.
 */
@Pseudo
@Mixin(targets = "dev.marie.framework.ui.itemeditor.ItemEditorJeiPlugin")
public abstract class MariesLibItemEditorJeiMixin {
    @WrapOperation(
            method = "registerGuiHandlers(Lmezz/jei/api/registration/IGuiHandlerRegistration;)V",
            at = @At(value = "INVOKE",
                    target = "Lmezz/jei/api/registration/IGuiHandlerRegistration;addGhostIngredientHandler(Ljava/lang/Class;Lmezz/jei/api/gui/handlers/IGhostIngredientHandler;)V"),
            require = 0)
    private void oalgocraft$skipBlacklistedScreen(IGuiHandlerRegistration registration, Class<?> guiClass,
                                                  IGhostIngredientHandler<?> handler, Operation<Void> original) {
        if (guiClass == Screen.class || guiClass == InventoryScreen.class || guiClass == CreativeModeInventoryScreen.class) {
            return;
        }
        original.call(registration, guiClass, handler);
    }
}
