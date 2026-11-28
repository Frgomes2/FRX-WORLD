package br.com.frxcode.frxworld.blocos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.item.crafting.CraftingRecipe;

/** Ponte para os testes automáticos (testes/Testes.java) chegarem nas partes internas da Mesa de Triagem. */
public final class TriagemTeste {
    private TriagemTeste() {}

    public static String categoria(ItemStack s) { return Triagem.categoria(s); }

    public static Object[] mapa() { return Triagem.mapaCategorias(); }

    public static java.util.List<String> placa(String texto) { return Triagem.placaTeste(texto); }

    private static ChestBlockEntity bau() { return new ChestBlockEntity(BlockPos.ZERO, Blocks.CHEST.defaultBlockState()); }

    public static boolean armazemComum() { ChestBlockEntity b = bau(); return Triagem.ehArmazem(b, b.getBlockState()); }

    public static boolean armazemComSaque() {
        ChestBlockEntity b = bau();
        b.setLootTable(BuiltInLootTables.SIMPLE_DUNGEON, 1L);
        return Triagem.ehArmazem(b, b.getBlockState());
    }

    /** null = Lootr não está instalado. */
    public static Boolean armazemLootr() {
        Block l = BuiltInRegistries.BLOCK.get(new ResourceLocation("lootr", "lootr_chest"));
        if (l == Blocks.AIR) return null;
        return Triagem.ehArmazem(bau(), l.defaultBlockState());
    }

    public static boolean armazemEnder() { return Triagem.ehArmazem(bau(), Blocks.ENDER_CHEST.defaultBlockState()); }

    public static boolean noTerreno(ServerLevel nv, BlockPos b) { return Triagem.noTerreno(nv, b); }

    /** Quantas unidades a mesa fez (0 se a receita não existe). */
    public static int craftar(ServerPlayer p, BlockPos mesa, String receita, int quantas) {
        CraftingRecipe r = MesaCraft.receita(p.serverLevel(), receita);
        if (r == null) return 0;
        return (Integer) MesaCraft.craftar(p, mesa, r, quantas)[0];
    }
}
