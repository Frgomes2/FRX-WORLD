package br.com.frxcode.frxworld.blocos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;
import net.minecraftforge.items.wrapper.RangedWrapper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

/**
 * Aba "Craftar" da Mesa de Triagem: receitas de mesa de trabalho (do jogo e dos mods) feitas com o que está nos baús
 * em volta e na mochila (sem a barra rápida). Cada unidade é montada numa grade 3×3 de verdade, conferida pela própria
 * receita (matches) e montada por ela (assemble), então receitas que passam dados adiante (mochila maior, item tingido)
 * funcionam igual à mesa de trabalho. Em receitas com opções (qualquer tábua), usa primeiro o item que há em maior quantidade.
 */
public final class MesaCraft {
    private MesaCraft() {}

    /** Onde há itens para usar: os baús do alcance e a mochila (sem a barra rápida e sem a armadura). */
    static List<IItemHandler> fontes(ServerPlayer p, BlockPos mesa) {
        List<IItemHandler> l = new ArrayList<>();
        for (Triagem.Bau b : Triagem.baus0(p.serverLevel(), mesa, p)) l.add(b.h);
        l.add(new RangedWrapper(new PlayerMainInvWrapper(p.getInventory()), 9, 36));
        return l;
    }

    static CraftingRecipe receita(ServerLevel nv, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return null;
        Optional<? extends Recipe<?>> r = nv.getRecipeManager().byKey(rl);
        return r.isPresent() && r.get() instanceof CraftingRecipe c && c.getType() == RecipeType.CRAFTING && !c.isSpecial() ? c : null;
    }

    /** Quanto de cada item (que serve no ingrediente) existe nas fontes. */
    private static Map<net.minecraft.world.item.Item, Integer> contar(List<IItemHandler> fontes, Ingredient ing) {
        Map<net.minecraft.world.item.Item, Integer> m = new HashMap<>();
        for (IItemHandler h : fontes)
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.getStackInSlot(i);
                if (!s.isEmpty() && ing.test(s)) m.merge(s.getItem(), s.getCount(), Integer::sum);
            }
        return m;
    }

    private static String chave(Ingredient ing) {
        StringBuilder sb = new StringBuilder();
        Arrays.stream(ing.getItems()).map(s -> String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()))).sorted().distinct().forEach(x -> sb.append(x).append(','));
        return sb.toString();
    }

    /** Situação da receita para a tela: resultado, ingredientes (tem / precisa por unidade) e quantas dá para fazer. */
    static CompoundTag situacao(ServerPlayer p, BlockPos mesa, CraftingRecipe r) {
        ServerLevel nv = p.serverLevel();
        List<IItemHandler> fontes = fontes(p, mesa);
        Map<String, Ingredient> grupos = new LinkedHashMap<>();
        Map<String, Integer> vezes = new HashMap<>();
        for (Ingredient ing : r.getIngredients()) {
            if (ing.isEmpty()) continue;
            String k = chave(ing);
            grupos.putIfAbsent(k, ing);
            vezes.merge(k, 1, Integer::sum);
        }
        CompoundTag t = new CompoundTag();
        t.putString("id", r.getId().toString());
        t.put("res", r.getResultItem(nv.registryAccess()).save(new CompoundTag()));
        ListTag ings = new ListTag();
        int max = Integer.MAX_VALUE;
        for (Map.Entry<String, Ingredient> e : grupos.entrySet()) {
            Map<net.minecraft.world.item.Item, Integer> tem = contar(fontes, e.getValue());
            int total = tem.values().stream().mapToInt(Integer::intValue).sum(), prec = vezes.get(e.getKey());
            ItemStack exemplo = tem.isEmpty() ? (e.getValue().getItems().length > 0 ? e.getValue().getItems()[0].copyWithCount(1) : ItemStack.EMPTY)
                    : new ItemStack(Collections.max(tem.entrySet(), Map.Entry.comparingByValue()).getKey());
            CompoundTag i = new CompoundTag();
            i.put("s", exemplo.save(new CompoundTag()));
            i.putInt("tem", total);
            i.putInt("prec", prec);
            i.putInt("alt", e.getValue().getItems().length);
            ings.add(i);
            max = Math.min(max, total / Math.max(1, prec));
        }
        t.put("ings", ings);
        t.putInt("max", grupos.isEmpty() ? 0 : Math.min(max, 999));
        return t;
    }

    private record Tirado(IItemHandler h, int slot, ItemStack s) {}

    /** Faz até `quantas` unidades. Devolve quantas fez e o motivo de parar (vazio se fez todas). */
    static Object[] craftar(ServerPlayer p, BlockPos mesa, CraftingRecipe r, int quantas) {
        ServerLevel nv = p.serverLevel();
        List<IItemHandler> fontes = fontes(p, mesa);
        NonNullList<Ingredient> ingredientes = r.getIngredients();
        int w = 3, hgt = 3;
        if (r instanceof IShapedRecipe<?> sr) { w = sr.getRecipeWidth(); hgt = sr.getRecipeHeight(); }
        AbstractContainerMenu falso = new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player pl, int i) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player pl) { return false; }
        };
        int feitas = 0;
        String motivo = "";
        for (int u = 0; u < quantas; u++) {
            TransientCraftingContainer grade = new TransientCraftingContainer(falso, w, hgt);
            List<Tirado> tirados = new ArrayList<>();
            boolean faltou = false;
            int livre = 0;
            for (int k = 0; k < ingredientes.size() && k < w * hgt; k++) {
                Ingredient ing = ingredientes.get(k);
                if (ing.isEmpty()) continue;
                // usa primeiro o item que há em maior quantidade (não gasta o raro)
                Map<net.minecraft.world.item.Item, Integer> tem = contar(fontes, ing);
                List<net.minecraft.world.item.Item> ordem = new ArrayList<>(tem.keySet());
                ordem.sort((a, b) -> tem.get(b) - tem.get(a));
                ItemStack achou = ItemStack.EMPTY;
                busca:
                for (net.minecraft.world.item.Item it : ordem)
                    for (IItemHandler h : fontes)
                        for (int i = 0; i < h.getSlots(); i++) {
                            ItemStack s = h.getStackInSlot(i);
                            if (s.isEmpty() || s.getItem() != it || !ing.test(s)) continue;
                            ItemStack x = h.extractItem(i, 1, false);
                            if (x.isEmpty()) continue;
                            tirados.add(new Tirado(h, i, x.copy()));
                            achou = x;
                            break busca;
                        }
                if (achou.isEmpty()) { faltou = true; motivo = "faltou ingrediente"; break; }
                grade.setItem(r instanceof IShapedRecipe<?> ? k : livre++, achou);   // com forma: a posição da receita; sem forma: em ordem
            }
            if (faltou || !r.matches(grade, nv)) {
                if (!faltou) motivo = "a receita não aceitou os itens";
                for (Tirado t : tirados) devolver(p, t);
                break;
            }
            ItemStack resultado = r.assemble(grade, nv.registryAccess());
            NonNullList<ItemStack> sobras = r.getRemainingItems(grade);
            if (resultado.isEmpty()) { for (Tirado t : tirados) devolver(p, t); motivo = "a receita não deu resultado"; break; }
            dar(p, resultado);
            for (ItemStack s : sobras) if (!s.isEmpty()) dar(p, s.copy());   // balde vazio, garrafa...
            feitas++;
        }
        if (feitas > 0) nv.playSound(null, mesa, SoundEvents.VILLAGER_WORK_TOOLSMITH, SoundSource.BLOCKS, 0.7f, 1.1f);
        p.inventoryMenu.broadcastChanges();
        return new Object[]{feitas, motivo};
    }

    private static void devolver(ServerPlayer p, Tirado t) {
        ItemStack volta = t.h().insertItem(t.slot(), t.s(), false);
        if (!volta.isEmpty()) dar(p, volta);
    }

    private static void dar(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s) && !s.isEmpty()) p.drop(s, false);
    }
}
