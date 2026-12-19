package br.com.frxcode.frxworld.aventura;

import br.com.frxcode.frxworld.dungeon.Externos;
import br.com.frxcode.frxworld.progressao.ConfigJogo;
import br.com.frxcode.frxworld.progressao.Guilda;
import br.com.frxcode.frxworld.progressao.Sistema;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Bússola do Explorador (Explorer's Compass) presa ao rank da Guilda.
 * - Abaixo do Rank E não abre.
 * - Cada estrutura cadastrada no painel (Chefes de mods) tem nível recomendado; o jogador só pode buscar as que vão até o
 *   nível máximo do rank dele. Quanto maior o rank, mais estruturas liberadas. Estrutura não cadastrada fica livre.
 * O mod mostra a lista inteira na tela; a trava é no servidor: busca proibida volta a "parada" e o jogador é avisado.
 * A Bússola da Natureza (biomas) é livre.
 */
public class Bussolas {
    private static final ResourceLocation BUSSOLA = new ResourceLocation("explorerscompass", "explorerscompass");
    private static final int RANK_MINIMO = 1;   // E
    private static final Map<UUID, Long> AVISADO = new HashMap<>();

    private static boolean livre(ServerPlayer p) { return p.isCreative() || p.isSpectator(); }

    private static boolean ehBussola(ItemStack s) { return !s.isEmpty() && BUSSOLA.equals(ForgeRegistries.ITEMS.getKey(s.getItem())); }

    /** Maior nível de estrutura que o rank deixa buscar (o último rank não tem teto). */
    private static int teto(int indice) {
        if (indice >= ConfigJogo.totalRanks() - 1) return Integer.MAX_VALUE;
        return ConfigJogo.nivelMinDoRank(indice + 1) - 1;
    }

    /** Menor rank cujo teto cobre o nível. */
    private static String rankPara(int nivel) {
        for (int i = RANK_MINIMO; i < ConfigJogo.totalRanks(); i++) if (teto(i) >= nivel) return ConfigJogo.nomeRank(i);
        return ConfigJogo.nomeRank(ConfigJogo.totalRanks() - 1);
    }

    private static void avisar(ServerPlayer p, String titulo, String texto) {
        long agora = System.currentTimeMillis();
        Long ult = AVISADO.get(p.getUUID());
        if (ult != null && agora - ult < 4000) return;
        AVISADO.put(p.getUUID(), agora);
        Sistema.avisar(p, titulo, texto, Sistema.VERMELHO);
    }

    @SubscribeEvent
    public void aoUsar(PlayerInteractEvent.RightClickItem ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || livre(p) || !ehBussola(ev.getItemStack())) return;
        if (Guilda.indice(p) >= RANK_MINIMO) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.FAIL);
        avisar(p, "Bússola do Explorador", "Exige Rank " + ConfigJogo.nomeRank(RANK_MINIMO) + " da Guilda.");
    }

    @SubscribeEvent
    public void aCadaTick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ev.getServer().getTickCount() % 20 != 7) return;
        for (ServerPlayer p : ev.getServer().getPlayerList().getPlayers()) {
            if (livre(p)) continue;
            var inv = p.getInventory();
            for (int i = 0; i < inv.getContainerSize(); i++) conferir(p, inv.getItem(i));
        }
    }

    private static void conferir(ServerPlayer p, ItemStack s) {
        if (!ehBussola(s) || !s.hasTag()) return;
        CompoundTag t = s.getTag();
        int estado = t.getInt("State");
        if (estado != 1 && estado != 2) return;   // 1 = buscando, 2 = achou
        int rank = Guilda.indice(p);
        if (rank < RANK_MINIMO) {
            t.putInt("State", 0);
            t.remove("PrevPos");
            avisar(p, "Bússola do Explorador", "Exige Rank " + ConfigJogo.nomeRank(RANK_MINIMO) + " da Guilda.");
            return;
        }
        String chave = t.getString("StructureKey");
        int nivel = Externos.nivelEstrutura(chave);
        if (nivel < 0 || nivel <= teto(rank)) return;
        t.putInt("State", 0);
        t.remove("PrevPos");
        avisar(p, "Bússola do Explorador", "Essa estrutura é de nível " + nivel + " e exige Rank " + rankPara(nivel) + " da Guilda. Seu rank libera até o nível " + teto(rank) + ".");
    }
}
