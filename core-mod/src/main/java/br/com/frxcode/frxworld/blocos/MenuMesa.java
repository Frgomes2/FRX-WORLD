package br.com.frxcode.frxworld.blocos;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Menu da Mesa de Triagem: o inventário do jogador (como num baú) e um espaço de entrada. O que o jogador solta no espaço de
 * entrada (ou manda com Shift+clique do inventário) vai na hora para o baú certo em volta da mesa; o que não couber volta para ele.
 * A grade com o que há nos baús, as abas e o crafting continuam desenhados pela tela (cliente/TelaMesa) com os dados de MesaTela.
 */
public class MenuMesa extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, FrxWorld.MOD_ID);
    public static final RegistryObject<MenuType<MenuMesa>> TIPO = MENUS.register("mesa_triagem",
            () -> IForgeMenuType.create((id, inv, buf) -> new MenuMesa(id, inv, buf.readBlockPos())));

    public static final int ENTRADA = 0;
    /** Posições na tela (a tela usa as mesmas). */
    public static final int INV_X = 12, INV_Y = 222, BARRA_Y = 280, ENTRADA_X = 260, ENTRADA_Y = 246;

    public final BlockPos mesa;
    private final Player jogador;
    private boolean processando;

    public final Container entrada = new SimpleContainer(1) {
        @Override public void setChanged() { super.setChanged(); slotsChanged(this); }
    };

    public static void registrar(IEventBus modBus) { MENUS.register(modBus); }

    public MenuMesa(int id, Inventory inv, BlockPos mesa) {
        super(TIPO.get(), id);
        this.mesa = mesa;
        this.jogador = inv.player;
        addSlot(new Slot(entrada, 0, ENTRADA_X, ENTRADA_Y));
        for (int l = 0; l < 3; l++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + l * 9 + 9, INV_X + c * 18, INV_Y + l * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, BARRA_Y));
    }

    /** Item solto no espaço de entrada: vai para os baús na hora; o resto volta para o jogador. */
    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
        if (c != entrada || processando || !(jogador instanceof ServerPlayer sp) || entrada.isEmpty()) return;
        processando = true;
        try {
            ItemStack s = entrada.removeItemNoUpdate(0);
            ItemStack sobra = MesaTela.depositar(sp, mesa, s);
            if (!sobra.isEmpty() && !sp.getInventory().add(sobra)) sp.drop(sobra, false);
        } finally { processando = false; }
    }

    @Override
    public boolean stillValid(Player p) {
        if (p.level().isClientSide()) return true;
        return p.distanceToSqr(mesa.getX() + 0.5, mesa.getY() + 0.5, mesa.getZ() + 0.5) <= 100
                && p.level().getBlockState(mesa).getBlock() instanceof BlocoTriagem
                && br.com.frxcode.frxworld.protecao.Terrenos.podeUsar(p, mesa);
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide()) clearContainer(p, entrada);
    }

    /** Shift+clique: do inventário, vai direto para os baús (o resto fica no lugar); do espaço de entrada, volta para o inventário. */
    @Override
    public ItemStack quickMoveStack(Player p, int indice) {
        Slot slot = slots.get(indice);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        if (indice == ENTRADA) {
            ItemStack s = slot.getItem();
            if (!moveItemStackTo(s, 1, slots.size(), true)) return ItemStack.EMPTY;
            if (s.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
            return ItemStack.EMPTY;
        }
        if (p instanceof ServerPlayer sp) {
            ItemStack sobra = MesaTela.depositar(sp, mesa, slot.getItem().copy());
            slot.set(sobra);
        }
        return ItemStack.EMPTY;   // uma vez só por clique (o que sobrou fica no lugar, sem repetir)
    }
}
