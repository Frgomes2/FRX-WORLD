package br.com.frxcode.frxworld.blocos;

import br.com.frxcode.frxworld.protecao.Terrenos;
import br.com.frxcode.frxworld.rede.AbrirMenu;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * Tela da Mesa de Triagem: guardar a mochila e pesquisar/pegar o que está nos baús em volta.
 * Lê os baús só quando a tela abre ou depois de cada ação (nada fica vigiando). Tudo que sai dos baús passa pelo servidor,
 * que confere o que ainda está lá antes de entregar (sem duplicar item).
 */
public final class MesaTela {
    public static final int GUARDAR = 0, PEGAR = 1, PEGAR_TUDO = 2, ATUALIZAR = 3;
    private static final int MAX_TIPOS = 1500;

    private static final class Aberta {
        final BlockPos mesa; final List<ItemStack> tipos; String receita = "";
        Aberta(BlockPos m, List<ItemStack> t) { mesa = m; tipos = t; }
    }
    private static final Map<UUID, Aberta> ABERTAS = new HashMap<>();

    private MesaTela() {}

    private static final class Soma {
        final ItemStack proto; long n; final List<String> onde = new ArrayList<>(); final String cat;
        Soma(ItemStack s) { proto = s.copyWithCount(1); cat = Triagem.categoria(s); }
    }

    /** Abre a tela (menu com o inventário do jogador) e manda os dados dos baús. */
    public static void abrir(ServerPlayer p, BlockPos mesa) {
        ServerLevel nv = p.serverLevel();
        if (!Triagem.noTerreno(nv, mesa)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("A Mesa de Triagem só funciona dentro de um terreno.").withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        if (!Terrenos.podeUsar(p, mesa)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Esta mesa fica no terreno de outra pessoa.").withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        BlockPos m = mesa.immutable();
        net.minecraftforge.network.NetworkHooks.openScreen(p, new net.minecraft.world.SimpleMenuProvider((id, inv, jog) -> new MenuMesa(id, inv, m),
                net.minecraft.network.chat.Component.literal("Mesa de Triagem")), buf -> buf.writeBlockPos(m));
        enviar(p, m, "", false);
    }

    // ------------------------------------------------------------------ soltar item na tela (espaço de entrada ou Shift+clique)

    /** Mesa a atualizar na tela de cada jogador depois de guardar (no máximo a cada 1/4 s, para Shift+cliques seguidos). */
    private record Atualizar(BlockPos mesa, String msg, long quando) {}
    private static final Map<UUID, Atualizar> PARA_ATUALIZAR = new HashMap<>();

    /** Guarda a pilha nos baús certos. Devolve o que não coube (ou o que fica com o jogador, como moedas e mochilas). */
    public static ItemStack depositar(ServerPlayer p, BlockPos mesa, ItemStack s) {
        if (s.isEmpty()) return s;
        ServerLevel nv = p.serverLevel();
        if (!Triagem.noTerreno(nv, mesa) || !Terrenos.podeUsar(p, mesa)) return s;
        String nome = s.getHoverName().getString();
        int antes = s.getCount();
        if (Triagem.ficaComJogador(s)) { pedirAtualizar(p, mesa, nome + ": fica com você (moedas, mochilas e caixas não vão para os baús)."); return s; }
        net.minecraftforge.items.ItemStackHandler h = new net.minecraftforge.items.ItemStackHandler(1);
        h.setStackInSlot(0, s);
        List<ItemStack> fora = new ArrayList<>();
        String onde = Triagem.guardarHandler(p, mesa, h, fora::add);
        ItemStack sobra = h.getStackInSlot(0).copy();
        for (ItemStack f : fora) { if (!p.getInventory().add(f)) p.drop(f, false); }
        int foi = antes - sobra.getCount();
        String msg = onde == null ? "Nenhum baú por perto." : foi > 0 ? "Guardado: " + foi + "× " + nome + (onde.isEmpty() ? "" : " → " + onde)
                : "Nenhum baú aceitou " + nome + ": ponha um baú vazio por perto.";
        pedirAtualizar(p, mesa, msg);
        return sobra;
    }

    private static void pedirAtualizar(ServerPlayer p, BlockPos mesa, String msg) {
        Atualizar antes = PARA_ATUALIZAR.get(p.getUUID());
        PARA_ATUALIZAR.put(p.getUUID(), new Atualizar(mesa, msg, antes != null ? antes.quando : System.currentTimeMillis()));
    }

    /** Chamado a cada tick do servidor (TriagemEventos): manda a tela atualizada a quem guardou algo. */
    public static void tick(net.minecraft.server.MinecraftServer s) {
        if (PARA_ATUALIZAR.isEmpty()) return;
        long agora = System.currentTimeMillis();
        for (Iterator<Map.Entry<UUID, Atualizar>> it = PARA_ATUALIZAR.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Atualizar> e = it.next();
            if (agora - e.getValue().quando < 250) continue;
            it.remove();
            ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
            if (p != null && p.containerMenu instanceof MenuMesa) enviar(p, e.getValue().mesa, e.getValue().msg);
        }
    }

    private static void enviar(ServerPlayer p, BlockPos mesa, String msg) { enviar(p, mesa, msg, false); }

    private static void enviar(ServerPlayer p, BlockPos mesa, String msg, boolean abrir) {
        ServerLevel nv = p.serverLevel();
        if (!Triagem.noTerreno(nv, mesa)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("A Mesa de Triagem só funciona dentro de um terreno.").withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        // mesma regra dos baús do terreno: só quem pode usar (abrir baú) ali usa a mesa
        if (!br.com.frxcode.frxworld.protecao.Terrenos.podeUsar(p, mesa)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Esta mesa fica no terreno de outra pessoa.").withStyle(net.minecraft.ChatFormatting.RED), true);
            fechar(p.getUUID());
            return;
        }
        if (!Terrenos.podeUsar(p, mesa)) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Esta mesa fica no terreno de outra pessoa.").withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        List<Triagem.Bau> baus = Triagem.baus0(nv, mesa, p);
        Map<String, Soma> somas = new LinkedHashMap<>();
        long totalItens = 0;
        int espacos = 0, livres = 0;
        for (Triagem.Bau b : baus) {
            Triagem.rotular(nv, b);
            String rot = b.rotulo() + " (" + b.pos.getX() + ", " + b.pos.getY() + ", " + b.pos.getZ() + ")";
            for (int i = 0; i < b.h.getSlots(); i++) {
                ItemStack s = b.h.getStackInSlot(i);
                espacos++;
                if (s.isEmpty()) { livres++; continue; }
                totalItens += s.getCount();
                String chave = ForgeRegistries.ITEMS.getKey(s.getItem()) + (s.hasTag() ? "|" + s.getTag() : "");
                Soma so = somas.get(chave);
                if (so == null) {
                    if (somas.size() >= MAX_TIPOS) continue;
                    so = new Soma(s);
                    somas.put(chave, so);
                }
                so.n += s.getCount();
                if (so.onde.size() < 3 && !so.onde.contains(rot)) so.onde.add(rot);
            }
        }
        List<Soma> lista = new ArrayList<>(somas.values());
        lista.sort(Comparator.comparing(x -> x.proto.getHoverName().getString(), String.CASE_INSENSITIVE_ORDER));
        List<ItemStack> tipos = new ArrayList<>();
        ListTag itens = new ListTag();
        for (Soma so : lista) {
            tipos.add(so.proto);
            CompoundTag t = new CompoundTag();
            ItemStack mostrar = so.proto.copy();
            if (mostrar.hasTag() && mostrar.getTag().toString().length() > 4000) mostrar.setTag(null);   // item com dados enormes (mochila cheia): só o desenho
            t.put("s", mostrar.save(new CompoundTag()));
            t.putLong("n", so.n);
            t.putString("c", so.cat);
            t.putString("o", String.join("\n", so.onde));
            itens.add(t);
        }
        Aberta antes = ABERTAS.get(p.getUUID());
        Aberta ab = new Aberta(mesa.immutable(), tipos);
        if (antes != null && antes.mesa.equals(ab.mesa)) ab.receita = antes.receita;   // a receita escolhida continua na tela
        ABERTAS.put(p.getUUID(), ab);
        CompoundTag d = new CompoundTag();
        if (!ab.receita.isEmpty()) {
            net.minecraft.world.item.crafting.CraftingRecipe r = MesaCraft.receita(nv, ab.receita);
            if (r != null) d.put("receita", MesaCraft.situacao(p, mesa, r));
        }
        d.put("itens", itens);
        d.putInt("baus", baus.size());
        d.putLong("totalItens", totalItens);
        d.putInt("espacos", espacos);
        d.putInt("livres", livres);
        d.putString("msg", msg);
        d.putBoolean("abrir", abrir);
        Rede.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("mesa", d));
    }

    public static final int FECHOU = 9;

    public static void acao(ServerPlayer p, AcaoMenu a) {
        if (a.acao() == FECHOU) { fechar(p.getUUID()); return; }
        Aberta ab = ABERTAS.get(p.getUUID());
        if (ab == null || p.distanceToSqr(ab.mesa.getX() + 0.5, ab.mesa.getY() + 0.5, ab.mesa.getZ() + 0.5) > 100
                || !(p.serverLevel().getBlockState(ab.mesa).getBlock() instanceof BlocoTriagem)
                || !br.com.frxcode.frxworld.protecao.Terrenos.podeUsar(p, ab.mesa)) return;   // perdeu o acesso com a tela aberta
        switch (a.acao()) {
            case GUARDAR -> {
                int modo = (int) Math.max(0, Math.min(2, a.valor()));
                Triagem.triar(p, ab.mesa, modo);
                enviar(p, ab.mesa, modo == Triagem.INVENTARIO ? "Inventário guardado nos baús." : modo == Triagem.MOCHILA ? "Mochila guardada nos baús." : "Mochila da mesa guardada nos baús.");
            }
            case PEGAR, PEGAR_TUDO -> {
                int i = (int) a.valor();
                if (i < 0 || i >= ab.tipos.size()) return;
                ItemStack proto = ab.tipos.get(i);
                int pegou = retirar(p, ab.mesa, proto, a.acao() == PEGAR_TUDO ? Integer.MAX_VALUE : proto.getMaxStackSize());
                if (pegou > 0) p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
                enviar(p, ab.mesa, pegou > 0 ? "Pegou " + pegou + "× " + proto.getHoverName().getString() + "." : "Não deu: mochila cheia ou o item já saiu dos baús.");
            }
            default -> enviar(p, ab.mesa, "");
        }
    }

    /** Tira dos baús até `quer` unidades iguais ao modelo e põe na mochila; o que não couber volta para o baú. */
    private static int retirar(ServerPlayer p, BlockPos mesa, ItemStack proto, int quer) {
        int pegou = 0;
        for (Triagem.Bau b : Triagem.baus0(p.serverLevel(), mesa, p)) {
            for (int i = 0; i < b.h.getSlots() && pegou < quer; i++) {
                ItemStack s = b.h.getStackInSlot(i);
                if (s.isEmpty() || !ItemStack.isSameItemSameTags(s, proto)) continue;
                ItemStack tirado = b.h.extractItem(i, Math.min(quer - pegou, s.getCount()), false);
                if (tirado.isEmpty()) continue;
                int veio = tirado.getCount();
                p.getInventory().add(tirado);   // o que sobrar fica em `tirado`
                pegou += veio - tirado.getCount();
                if (!tirado.isEmpty()) {   // mochila cheia: devolve ao baú
                    ItemStack volta = b.h.insertItem(i, tirado, false);
                    if (!volta.isEmpty()) volta = ItemHandlerHelper.insertItemStacked(b.h, volta, false);
                    if (!volta.isEmpty()) p.drop(volta, false);
                    p.inventoryMenu.broadcastChanges();
                    return pegou;
                }
            }
            if (pegou >= quer) break;
        }
        p.inventoryMenu.broadcastChanges();
        return pegou;
    }

    /** Aba Craftar: ver a receita escolhida ou craftar N unidades dela. */
    public static void craft(ServerPlayer p, br.com.frxcode.frxworld.rede.AcaoCraft a) {
        Aberta ab = ABERTAS.get(p.getUUID());
        if (ab == null || p.distanceToSqr(ab.mesa.getX() + 0.5, ab.mesa.getY() + 0.5, ab.mesa.getZ() + 0.5) > 100
                || !(p.serverLevel().getBlockState(ab.mesa).getBlock() instanceof BlocoTriagem)
                || !br.com.frxcode.frxworld.protecao.Terrenos.podeUsar(p, ab.mesa)) return;
        net.minecraft.world.item.crafting.CraftingRecipe r = MesaCraft.receita(p.serverLevel(), a.receita());
        if (r == null) { enviar(p, ab.mesa, "Essa receita não pode ser feita na mesa."); return; }
        ab.receita = a.receita();
        if (a.acao() == br.com.frxcode.frxworld.rede.AcaoCraft.CRAFTAR) {
            Object[] res = MesaCraft.craftar(p, ab.mesa, r, Math.max(1, Math.min(999, a.quantas())));
            int feitas = (int) res[0];
            String nome = r.getResultItem(p.serverLevel().registryAccess()).getHoverName().getString();
            enviar(p, ab.mesa, feitas > 0 ? "Craftou " + feitas + "× " + nome + (feitas < a.quantas() ? " (parou: " + res[1] + ")." : ".") : "Não deu para craftar: " + res[1] + ".");
        } else enviar(p, ab.mesa, "");
    }

    public static void fechar(UUID quem) { ABERTAS.remove(quem); PARA_ATUALIZAR.remove(quem); }
}
