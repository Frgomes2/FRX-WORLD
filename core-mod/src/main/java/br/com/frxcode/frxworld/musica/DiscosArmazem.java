package br.com.frxcode.frxworld.musica;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.UUID;

/**
 * Discos do painel nos toca-discos das mochilas e baús do Sophisticated (Módulo de Toca-discos, comum e avançado).
 * O Sophisticated Core tem uma lista de "tratadores de disco" (IDiscHandler); aqui entra um para o nosso disco, feito
 * por reflexão (sem depender do mod para compilar). Ao tocar, manda a música para quem está a até 128 blocos (o cliente
 * entrega ao tocador do próprio Sophisticated, que segue a mochila e para no botão parar) e avisa o servidor dele de
 * quanto tempo a música dura (passa para a próxima, repete etc.).
 * A Mochila do Viajante (Traveler's Backpack) é tratada por mixin: mixin/MochilaViajanteDisco e MochilaViajanteTelaDisco.
 */
public final class DiscosArmazem {
    private DiscosArmazem() {}

    public static void registrar() {
        if (!ModList.get().isLoaded("sophisticatedcore")) return;
        try {
            Class<?> iface = Class.forName("net.p3pp3rf1y.sophisticatedcore.api.IDiscHandler");
            Object h = Proxy.newProxyInstance(DiscosArmazem.class.getClassLoader(), new Class<?>[]{iface}, (proxy, m, a) -> switch (m.getName()) {
                case "getSongInfo" -> a[0] instanceof ItemStack s && Discos.ehDisco(s) ? Optional.of(s.getHoverName().getString()) : Optional.empty();
                case "playDisc" -> { tocar(a); yield null; }
                case "getMusicLengthInTicks" -> a[0] instanceof ItemStack s && Discos.ehDisco(s) ? Optional.of(Discos.duracaoTicks(s)) : Optional.empty();
                case "supports" -> a[0] instanceof ItemStack s && Discos.ehDisco(s);
                case "getRandomDisc" -> Optional.empty();
                case "getMusicDiscSize" -> 0;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == a[0];
                case "toString" -> "FRX-WORLD discos";
                default -> null;
            });
            Class.forName("net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.DiscHandlerRegistry").getMethod("registerHandler", iface).invoke(null, h);
            FrxWorld.LOG.info("Discos do painel liberados nos toca-discos do Sophisticated");
        } catch (Throwable t) { FrxWorld.LOG.warn("Discos: não registrei no Sophisticated: {}", t.toString()); }
    }

    private static Method guardarSom;

    /** playDisc(nível, BlockPos, uuid, disco, fim) ou playDisc(nível, Vec3, uuid, disco, idEntidade, fim). */
    private static void tocar(Object[] a) {
        ServerLevel n = (ServerLevel) a[0];
        UUID id = (UUID) a[2];
        ItemStack disco = (ItemStack) a[3];
        if (!Discos.ehDisco(disco)) return;
        Vec3 onde;
        int entidade = -1;
        Runnable fim;
        if (a[1] instanceof BlockPos p) { onde = Vec3.atCenterOf(p); fim = (Runnable) a[4]; }
        else { onde = (Vec3) a[1]; entidade = (Integer) a[4]; fim = (Runnable) a[5]; }
        CompoundTag d = new CompoundTag();
        d.putUUID("u", id);
        d.putInt("e", entidade);
        d.putDouble("x", onde.x); d.putDouble("y", onde.y); d.putDouble("z", onde.z);
        d.putString("som", Discos.som(disco.getTag().getString(Discos.NBT)).toString());
        Component aviso = Component.literal("♪ Tocando: " + disco.getHoverName().getString().replaceFirst("^Disco: ", "")).withStyle(ChatFormatting.LIGHT_PURPLE);
        for (ServerPlayer p : n.players()) {
            if (p.position().distanceToSqr(onde) > 128 * 128) continue;
            br.com.frxcode.frxworld.rede.Rede.CANAL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new br.com.frxcode.frxworld.rede.AbrirMenu("disco_armazem", d));
            if (p.position().distanceToSqr(onde) < 32 * 32) p.displayClientMessage(aviso, true);
        }
        try {
            if (guardarSom == null)
                guardarSom = Class.forName("net.p3pp3rf1y.sophisticatedcore.upgrades.jukebox.ServerStorageSoundHandler")
                        .getMethod("putSoundInfo", ServerLevel.class, UUID.class, Runnable.class, Vec3.class, long.class);
            guardarSom.invoke(null, n, id, fim, onde, n.getGameTime() + Discos.duracaoTicks(disco));
        } catch (Throwable t) { FrxWorld.LOG.warn("Discos: não avisei o Sophisticated da duração: {}", t.toString()); }
    }
}
