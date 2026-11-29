package br.com.frxcode.frxworld.blocos;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Chave do Selo de uma fenda (aventura/Fenda): só abre o selo do mesmo número, na mesma fenda; some quando a fenda acaba. */
public class ItemChaveFenda extends Item {
    private static final String[] ROMANOS = {"I", "II", "III", "IV", "V", "VI", "VII"};

    public ItemChaveFenda() { super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)); }

    public static ItemStack criar(long inst, int indice, String tema) {
        ItemStack st = new ItemStack(Blocos.CHAVE_FENDA.get());
        CompoundTag t = st.getOrCreateTag();
        t.putLong("frx_fenda", inst);
        t.putInt("frx_selo", indice);
        t.putString("frx_tema", tema);
        st.setHoverName(Component.literal("Chave do Selo " + ROMANOS[Math.min(ROMANOS.length - 1, Math.max(0, indice))])
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
        return st;
    }

    public static boolean eh(ItemStack st) { return !st.isEmpty() && st.getItem() instanceof ItemChaveFenda; }
    public static long inst(ItemStack st) { return st.getTag() == null ? -1 : st.getTag().getLong("frx_fenda"); }
    public static int indice(ItemStack st) { return st.getTag() == null ? -1 : st.getTag().getInt("frx_selo"); }

    @Override public boolean isFoil(ItemStack st) { return true; }

    @Override
    public void appendHoverText(ItemStack st, Level nivel, List<Component> linhas, TooltipFlag flag) {
        int i = indice(st);
        linhas.add(Component.literal("Abre o Selo " + ROMANOS[Math.min(ROMANOS.length - 1, Math.max(0, i))] + " da fenda"
                + (st.getTag() != null && st.getTag().contains("frx_tema") ? " (" + st.getTag().getString("frx_tema") + ")" : "") + ".").withStyle(ChatFormatting.GRAY));
        linhas.add(Component.literal("Clique com ela na pedra do meio do selo.").withStyle(ChatFormatting.DARK_GRAY));
        linhas.add(Component.literal("Some quando a fenda se fecha.").withStyle(ChatFormatting.DARK_GRAY));
    }
}
