package br.com.frxcode.frxworld.mixin;

import br.com.frxcode.frxworld.musica.Discos;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mochila do Viajante (Traveler's Backpack): o espaço do Módulo de Jukebox aceita também os discos do painel. */
@Mixin(targets = "com.tiviacz.travelersbackpack.inventory.upgrades.jukebox.JukeboxUpgrade$2", remap = false)
public abstract class MochilaViajanteDisco {
    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void frx$aceitaDisco(int slot, ItemStack s, CallbackInfoReturnable<Boolean> cir) {
        if (Discos.ehDisco(s)) cir.setReturnValue(true);
    }
}
