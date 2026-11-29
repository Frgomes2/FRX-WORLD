package br.com.frxcode.frxworld.mixin;

import br.com.frxcode.frxworld.musica.Discos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mochila do Viajante, no cliente: o botão tocar do Módulo de Jukebox toca o som do disco do painel e mostra o nome dele. */
@Mixin(targets = "com.tiviacz.travelersbackpack.inventory.upgrades.jukebox.JukeboxWidget", remap = false)
public abstract class MochilaViajanteTelaDisco {
    @Inject(method = "getFromDisk", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void frx$som(ItemStack s, CallbackInfoReturnable<SoundEvent> cir) {
        if (Discos.ehDisco(s)) cir.setReturnValue(Discos.somDe(s));
    }

    @Inject(method = "getDescription", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void frx$nome(ItemStack s, CallbackInfoReturnable<Component> cir) {
        if (Discos.ehDisco(s)) cir.setReturnValue(Component.literal(s.getHoverName().getString().replaceFirst("^Disco: ", "")));
    }
}
