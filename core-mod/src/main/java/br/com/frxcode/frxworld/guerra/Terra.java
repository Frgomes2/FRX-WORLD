package br.com.frxcode.frxworld.guerra;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * A Terra dos Reinos: a dimensão onde fica o reino de cada jogador.
 * Aqui ficam a entrada e a saída. Ao entrar, o inventário do mundo principal (com acessórios, efeitos, vida e lugar)
 * é guardado num arquivo da conta e o jogador recebe o inventário do reino; ao sair, a troca é desfeita.
 * Nada passa de um lado para o outro.
 */
public final class Terra {
    public static final ResourceKey<Level> MUNDO = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(FrxWorld.MOD_ID, "terra_reinos"));
    /** Altura do chão (o bloco de grama). O jogador anda em CHAO + 1. */
    public static final int CHAO = 63;
    private static final String PERS = Player.PERSISTED_NBT_TAG, SELO = "frx_reino_dentro";

    private Terra() {}

    public static ServerLevel mundo(MinecraftServer s) { return s.getLevel(MUNDO); }
    public static boolean aqui(Level l) { return l != null && l.dimension() == MUNDO; }

    private static CompoundTag persistente(Player p) {
        CompoundTag raiz = p.getPersistentData();
        if (!raiz.contains(PERS)) raiz.put(PERS, new CompoundTag());
        return raiz.getCompound(PERS);
    }

    /** O jogador entrou pelo caminho normal e está com o inventário do reino. */
    public static boolean dentro(Player p) { return p != null && persistente(p).getBoolean(SELO); }

    /** Admin em modo criativo: mexe em tudo. */
    public static boolean admin(Player p) { return p != null && p.isCreative() && p.hasPermissions(2); }

    // ------------------------------------------------------------------ arquivo da conta

    static Path pasta(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("frx_reinos"); }
    private static Path arquivo(MinecraftServer s, UUID conta) { return pasta(s).resolve("jogadores").resolve(conta + ".dat"); }

    private static CompoundTag ler(MinecraftServer s, UUID conta) {
        Path a = arquivo(s, conta);
        try { if (Files.exists(a)) return NbtIo.readCompressed(a.toFile()); }
        catch (Exception e) { FrxWorld.LOG.error("Terra dos Reinos: não li o arquivo de {}", conta, e); return null; }
        return new CompoundTag();
    }

    /** Grava com cópia de segurança do arquivo anterior. Devolve false se não conseguiu (aí nada pode ser trocado). */
    private static boolean gravar(MinecraftServer s, UUID conta, CompoundTag t) {
        Path a = arquivo(s, conta), temp = a.resolveSibling(conta + ".tmp"), copia = a.resolveSibling(conta + ".bak");
        try {
            Files.createDirectories(a.getParent());
            NbtIo.writeCompressed(t, temp.toFile());
            if (Files.exists(a)) Files.copy(a, copia, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp, a, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (Exception e) { FrxWorld.LOG.error("Terra dos Reinos: não gravei o arquivo de {}", conta, e); return false; }
    }

    // ------------------------------------------------------------------ acessórios (Curios), por reflexão como no X1

    private static net.minecraftforge.items.IItemHandlerModifiable acessorios(ServerPlayer p) {
        try {
            Object talvez = Class.forName("top.theillusivec4.curios.api.CuriosApi").getMethod("getCuriosInventory", net.minecraft.world.entity.LivingEntity.class).invoke(null, p);
            Object inventario = ((net.minecraftforge.common.util.LazyOptional<?>) talvez).resolve().orElse(null);
            if (inventario == null) return null;
            Object todos = inventario.getClass().getMethod("getEquippedCurios").invoke(inventario);
            return todos instanceof net.minecraftforge.items.IItemHandlerModifiable h ? h : null;
        } catch (Throwable e) { return null; }
    }

    private static ListTag tirarAcessorios(ServerPlayer p, boolean limpar) {
        ListTag l = new ListTag();
        net.minecraftforge.items.IItemHandlerModifiable h = acessorios(p);
        if (h == null) return l;
        for (int i = 0; i < h.getSlots(); i++) {
            ItemStack st = h.getStackInSlot(i);
            if (st.isEmpty()) continue;
            CompoundTag c = st.save(new CompoundTag());
            c.putInt("frx_espaco", i);
            l.add(c);
            if (limpar) h.setStackInSlot(i, ItemStack.EMPTY);
        }
        return l;
    }

    private static void porAcessorios(ServerPlayer p, ListTag l) {
        net.minecraftforge.items.IItemHandlerModifiable h = acessorios(p);
        for (Tag e : l) {
            CompoundTag c = (CompoundTag) e;
            ItemStack st = ItemStack.of(c);
            int i = c.getInt("frx_espaco");
            if (st.isEmpty()) continue;
            if (h != null && i < h.getSlots() && h.getStackInSlot(i).isEmpty()) h.setStackInSlot(i, st);
            else if (!p.getInventory().add(st)) p.drop(st, false);
        }
    }

    // ------------------------------------------------------------------ foto e troca

    private static CompoundTag fotografar(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.put("inv", p.getInventory().save(new ListTag()));
        t.put("curios", tirarAcessorios(p, false));
        ListTag efeitos = new ListTag();
        for (MobEffectInstance e : p.getActiveEffects()) efeitos.add(e.save(new CompoundTag()));
        t.put("efeitos", efeitos);
        t.putFloat("vida", p.getHealth());
        t.putInt("fome", p.getFoodData().getFoodLevel());
        t.putFloat("sat", p.getFoodData().getSaturationLevel());
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
        t.putFloat("yr", p.getYRot()); t.putFloat("xr", p.getXRot());
        return t;
    }

    /** Motivo pelo qual o jogador não pode ir para a Terra dos Reinos agora, ou null se pode. */
    public static String travaEntrada(ServerPlayer p) {
        if (mundo(p.server) == null) return "A Terra dos Reinos não existe neste servidor.";
        if (dentro(p) || aqui(p.level())) return "Você já está na Terra dos Reinos.";
        if (p.level().dimension() != Level.OVERWORLD) return "Só dá para ir à Terra dos Reinos a partir do mundo principal.";
        if (br.com.frxcode.frxworld.aventura.X1.emDuelo(p)) return "Termine o duelo primeiro.";
        if (p.isPassenger()) return "Desça da montaria primeiro.";
        if (p.getCombatTracker().getCombatDuration() > 0 && p.tickCount - p.getLastHurtByMobTimestamp() < 200) return "Você está em combate. Espere alguns segundos.";
        if (p.isDeadOrDying() || p.isSleeping()) return "Agora não dá.";
        return null;
    }

    /** Leva o jogador para o reino {@code alvo} (o dele ou um que está visitando). Devolve false se algo impediu. */
    public static boolean entrar(ServerPlayer p, ReinoJogador alvo) {
        String trava = travaEntrada(p);
        if (trava != null) { p.displayClientMessage(Component.literal(trava).withStyle(ChatFormatting.RED), false); return false; }
        MinecraftServer s = p.server;
        CompoundTag arq = ler(s, p.getUUID());
        if (arq == null) { p.displayClientMessage(Component.literal("Não consegui abrir os dados do seu reino. Avise um admin.").withStyle(ChatFormatting.RED), false); return false; }
        if (arq.getBoolean("dentro") && arq.contains("principal")) {
            // nunca pode acontecer (a foto anterior não foi devolvida): não grava por cima, para não perder itens
            FrxWorld.LOG.error("Terra dos Reinos: {} tem uma foto pendente e tentou entrar de novo.", p.getGameProfile().getName());
            p.displayClientMessage(Component.literal("Há itens seus guardados de uma visita anterior. Avise um admin antes de entrar de novo.").withStyle(ChatFormatting.RED), false);
            return false;
        }
        br.com.frxcode.frxworld.habilidades.Sombras.recolherTodas(p);
        p.closeContainer();
        // O jogador entra com tudo o que carrega (itens, acessórios, efeitos). A foto guarda só de onde ele veio.
        CompoundTag lugar = new CompoundTag();
        lugar.putBoolean("semTroca", true);
        lugar.putString("dim", p.level().dimension().location().toString());
        lugar.putDouble("x", p.getX()); lugar.putDouble("y", p.getY()); lugar.putDouble("z", p.getZ());
        lugar.putFloat("yr", p.getYRot()); lugar.putFloat("xr", p.getXRot());
        arq.put("principal", lugar);
        arq.putBoolean("dentro", true);
        arq.putLong("entrou", System.currentTimeMillis());
        if (!gravar(s, p.getUUID(), arq)) {
            p.displayClientMessage(Component.literal("Não consegui guardar o seu inventário, então a viagem foi cancelada.").withStyle(ChatFormatting.RED), false);
            return false;
        }
        // o inventário separado do reino acabou: o que estava guardado lá (das versões antigas) é entregue uma vez
        if (arq.contains("reino")) {
            for (Tag t : arq.getCompound("reino").getList("inv", Tag.TAG_COMPOUND)) {
                net.minecraft.world.item.ItemStack st = net.minecraft.world.item.ItemStack.of((CompoundTag) t);
                if (st.isEmpty() || (st.is(net.minecraft.world.item.Items.PAPER) && st.hasTag() && st.getTag().contains("frx_planta"))) continue;
                if (!p.getInventory().add(st)) p.drop(st, false);
            }
            arq.remove("reino");
            gravar(s, p.getUUID(), arq);
        }
        persistente(p).putBoolean(SELO, true);
        p.inventoryMenu.broadcastChanges();
        levar(p, alvo);
        FrxWorld.LOG.info("Terra dos Reinos: {} entrou (reino de {}).", p.getGameProfile().getName(), alvo.nick);
        return true;
    }

    /** Teleporta para a frente do portão do castelo do reino. */
    public static void levar(ServerPlayer p, ReinoJogador alvo) {
        ServerLevel n = mundo(p.server);
        if (n == null) return;
        p.stopRiding();
        p.teleportTo(n, alvo.cx() + 0.5, CHAO + 1, alvo.cz() + 13.5, 180, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
    }

    /** Devolve o inventário do mundo principal e guarda o do reino. Não mexe no lugar do jogador. */
    private static CompoundTag destrocar(ServerPlayer p) {
        MinecraftServer s = p.server;
        CompoundTag arq = ler(s, p.getUUID());
        persistente(p).putBoolean(SELO, false);
        if (arq == null || !arq.contains("principal")) {
            FrxWorld.LOG.error("Terra dos Reinos: {} saiu sem foto guardada.", p.getGameProfile().getName());
            return null;
        }
        CompoundTag foto = arq.getCompound("principal");
        p.closeContainer();
        if (foto.getBoolean("semTroca")) {   // entrou com o inventário todo: não há o que devolver, só o lugar
            arq.remove("principal");
            arq.putBoolean("dentro", false);
            Heroi.limpar(p);
            if (!gravar(s, p.getUUID(), arq)) FrxWorld.LOG.error("Terra dos Reinos: não gravei a saída de {}.", p.getGameProfile().getName());
            return foto;
        }
        CompoundTag reino = new CompoundTag();
        reino.put("inv", p.getInventory().save(new ListTag()));
        arq.put("reino", reino);
        arq.put("ultimaFoto", foto.copy());           // cópia de segurança da última foto devolvida
        arq.remove("principal");
        arq.putBoolean("dentro", false);
        p.getInventory().clearContent();
        tirarAcessorios(p, true);
        p.getInventory().load(foto.getList("inv", Tag.TAG_COMPOUND));
        porAcessorios(p, foto.getList("curios", Tag.TAG_COMPOUND));
        p.removeAllEffects();
        for (Tag e : foto.getList("efeitos", Tag.TAG_COMPOUND)) {
            MobEffectInstance ef = MobEffectInstance.load((CompoundTag) e);
            if (ef != null) p.addEffect(ef);
        }
        Heroi.limpar(p);   // o personagem volta a ser o do mundo principal antes de a vida ser devolvida
        p.setHealth(Math.max(1f, Math.min(p.getMaxHealth(), foto.getFloat("vida"))));
        p.getFoodData().setFoodLevel(foto.getInt("fome"));
        p.getFoodData().setSaturation(foto.getFloat("sat"));
        p.clearFire();
        p.inventoryMenu.broadcastChanges();
        if (!gravar(s, p.getUUID(), arq)) FrxWorld.LOG.error("Terra dos Reinos: não gravei a saída de {} (o inventário já foi devolvido).", p.getGameProfile().getName());
        return foto;
    }

    /** Sai da Terra dos Reinos e volta para onde estava no mundo principal. */
    public static void sair(ServerPlayer p) {
        if (!dentro(p)) {
            if (aqui(p.level())) paraOMundo(p, null);   // admin que veio por /tp: só volta
            return;
        }
        CompoundTag foto = destrocar(p);
        paraOMundo(p, foto);
        FrxWorld.LOG.info("Terra dos Reinos: {} saiu.", p.getGameProfile().getName());
    }

    private static void paraOMundo(ServerPlayer p, CompoundTag foto) {
        MinecraftServer s = p.server;
        p.stopRiding();
        ServerLevel destino = null;
        if (foto != null && foto.contains("dim")) {
            ResourceLocation id = ResourceLocation.tryParse(foto.getString("dim"));
            if (id != null) destino = s.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        }
        if (destino != null && destino.dimension() != MUNDO) p.teleportTo(destino, foto.getDouble("x"), foto.getDouble("y"), foto.getDouble("z"), foto.getFloat("yr"), foto.getFloat("xr"));
        else { BlockPos b = s.overworld().getSharedSpawnPos(); p.teleportTo(s.overworld(), b.getX() + 0.5, b.getY() + 1, b.getZ() + 0.5, 0, 0); }
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0;
    }

    /** O jogador saiu da dimensão por outro caminho (admin, portal de outro mod): devolve o inventário onde ele estiver. */
    static void saiuPorFora(ServerPlayer p) {
        if (!dentro(p)) return;
        destrocar(p);
        FrxWorld.LOG.warn("Terra dos Reinos: {} saiu da dimensão por fora; o inventário foi devolvido.", p.getGameProfile().getName());
    }

    /** Só entra na dimensão o que é do sistema dos reinos (marcado) ou jogador. */
    public static final String TAG = "frx_gr";
    /** Só entram os figurantes do reino e as invocações dos jogadores (sombras, lobos, golens das habilidades). */
    static boolean intruso(net.minecraft.world.entity.Entity e) {
        return e instanceof Mob && !e.getTags().contains(TAG) && !e.getTags().contains(br.com.frxcode.frxworld.habilidades.Habilidades.TAG_INVOCADO);
    }
}
