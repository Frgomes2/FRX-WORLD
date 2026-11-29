package br.com.frxcode.frxworld.cliente;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.UUID;

/**
 * Toca um disco do painel pelo toca-discos de uma mochila ou baú do Sophisticated (musica/DiscosArmazem): entrega o
 * som ao próprio tocador do Sophisticated Core (StorageSoundHandler), que segue a mochila ou o baú e para quando o
 * jogador aperta parar. Por reflexão: sem o mod instalado, não faz nada.
 */
final class ClienteDiscoArmazem {
    private ClienteDiscoArmazem() {}

    static void tocar(CompoundTag d) {
        try {
            Class<?> c = Class.forName("net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.StorageSoundHandler");
            SoundEvent som = SoundEvent.createVariableRangeEvent(new ResourceLocation(d.getString("som")));
            UUID id = d.getUUID("u");
            int entidade = d.getInt("e");
            if (entidade >= 0) c.getMethod("playStorageSound", SoundEvent.class, UUID.class, int.class).invoke(null, som, id, entidade);
            else c.getMethod("playStorageSound", SoundEvent.class, UUID.class, BlockPos.class)
                    .invoke(null, som, id, BlockPos.containing(d.getDouble("x"), d.getDouble("y"), d.getDouble("z")));
        } catch (Throwable t) { FrxWorld.LOG.warn("Disco na mochila: não toquei: {}", t.toString()); }
    }
}
