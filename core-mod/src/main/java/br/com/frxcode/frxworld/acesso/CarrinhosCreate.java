package br.com.frxcode.frxworld.acesso;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Proteção contra um erro do Create 6.0.8 que derruba o servidor (NullPointerException em
 * MinecartController.getWorld). O Create guarda cada carrinho de mina só por referência fraca: entre o
 * "isPresent()" e o "tick()" dele, o coletor de lixo pode apagar o carrinho e o tick quebra. Acontece mais
 * quando muito chunk é carregado e descarregado (pré-geração com o Chunky, minas abandonadas novas).
 *
 * Correção: logo antes do tick do Create (fim do tick do mundo, prioridade alta) seguramos uma referência
 * forte de cada carrinho da lista dele e tiramos da lista os que já sumiram; logo depois (prioridade
 * mínima) soltamos. Enquanto seguramos, o coletor não consegue apagar nenhum. Tudo por reflexão: sem o
 * Create instalado, ou se a classe mudar, a proteção só se desliga sozinha.
 */
public class CarrinhosCreate {
    private static boolean pronto, desligado;
    private static Field mapaPorUuid, comAcoplamento;
    private static Method obter, carrinho;
    private static final List<Object> SEGURANDO = new ArrayList<>();
    private static int removidos;

    private static boolean preparar() {
        if (pronto) return true;
        if (desligado) return false;
        try {
            Class<?> cap = Class.forName("com.simibubi.create.content.contraptions.minecart.capability.CapabilityMinecartController");
            Class<?> ctrl = Class.forName("com.simibubi.create.content.contraptions.minecart.capability.MinecartController");
            mapaPorUuid = cap.getField("loadedMinecartsByUUID");
            comAcoplamento = cap.getField("loadedMinecartsWithCoupling");
            obter = mapaPorUuid.getType().getMethod("get", net.minecraft.world.level.LevelAccessor.class);
            carrinho = ctrl.getMethod("cart");
            pronto = true;
            FrxWorld.LOG.info("[create] proteção dos carrinhos de mina ativa");
            return true;
        } catch (Throwable t) {
            desligado = true;
            FrxWorld.LOG.info("[create] proteção dos carrinhos desligada: {}", t.toString());
            return false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void antes(TickEvent.LevelTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ev.level.isClientSide() || !preparar()) return;
        SEGURANDO.clear();
        try {
            Level l = ev.level;
            @SuppressWarnings("unchecked")
            Map<UUID, Object> mapa = (Map<UUID, Object>) obter.invoke(mapaPorUuid.get(null), l);
            if (mapa == null || mapa.isEmpty()) return;
            @SuppressWarnings("unchecked")
            Set<UUID> acoplados = (Set<UUID>) obter.invoke(comAcoplamento.get(null), l);
            Iterator<Map.Entry<UUID, Object>> it = mapa.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<UUID, Object> e = it.next();
                Object c = e.getValue() == null ? null : carrinho.invoke(e.getValue());
                if (c != null) { SEGURANDO.add(c); continue; }
                it.remove();
                if (acoplados != null) acoplados.remove(e.getKey());
                if (++removidos % 50 == 1) FrxWorld.LOG.info("[create] carrinho de mina perdido tirado da lista do Create (total {})", removidos);
            }
        } catch (Throwable t) {
            desligado = true; pronto = false; SEGURANDO.clear();
            FrxWorld.LOG.warn("[create] proteção dos carrinhos falhou e foi desligada: {}", t.toString());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void depois(TickEvent.LevelTickEvent ev) {
        if (ev.phase == TickEvent.Phase.END) SEGURANDO.clear();
    }
}
