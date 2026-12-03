package br.com.frxcode.frxworld.progressao;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Desgaste da armadura do jogador. O jogo tira de cada peça um quarto do dano do golpe, e esse dano já vem multiplicado pelo
 * nível do monstro, pela zona e pelas fendas; como o jogador do FRX também tem muito mais vida, ele aguenta muito mais golpes e
 * a armadura se acabava numa dungeon. Aqui o desgaste de cada golpe é cortado para a porcentagem do painel
 * (Admin → Ajustes de combate, "Desgaste da armadura", padrão 35%), nunca menos de 1 ponto.
 *
 * Como funciona: logo antes de a armadura absorver o golpe, guarda o desgaste de cada peça; logo depois, devolve a parte cortada.
 * Peça que quebrou no golpe não volta.
 */
public class DesgasteArmadura {
    private static final EquipmentSlot[] PECAS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Map<UUID, Object[]> ANTES = new HashMap<>();   // [ItemStack x4, int x4]

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void antes(LivingHurtEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p) || ev.isCanceled() || ev.getAmount() <= 0) return;
        Object[] foto = new Object[8];
        for (int i = 0; i < 4; i++) {
            ItemStack st = p.getItemBySlot(PECAS[i]);
            foto[i] = st;
            foto[4 + i] = st.isDamageableItem() ? st.getDamageValue() : -1;
        }
        ANTES.put(p.getUUID(), foto);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void depois(LivingDamageEvent ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        Object[] foto = ANTES.remove(p.getUUID());
        if (foto == null) return;
        double fica = ConfigJogo.combate("armaduraDesgastePct", 35, 5, 100) / 100.0;
        if (fica >= 0.999) return;
        for (int i = 0; i < 4; i++) {
            int antes = (int) foto[4 + i];
            ItemStack st = p.getItemBySlot(PECAS[i]);
            if (antes < 0 || st != foto[i] || st.isEmpty() || !st.isDamageableItem()) continue;   // trocou ou quebrou: não mexe
            int gasto = st.getDamageValue() - antes;
            if (gasto <= 1) continue;
            int novo = antes + Math.max(1, (int) Math.round(gasto * fica));
            st.setDamageValue(Math.min(st.getMaxDamage() - 1, novo));
        }
    }

    @SubscribeEvent
    public void aoSair(PlayerEvent.PlayerLoggedOutEvent ev) { ANTES.remove(ev.getEntity().getUUID()); }
}
