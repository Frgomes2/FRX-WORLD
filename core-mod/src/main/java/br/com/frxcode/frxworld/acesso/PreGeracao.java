package br.com.frxcode.frxworld.acesso;

import br.com.frxcode.frxworld.FrxWorld;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Pré-geração do mapa (Chunky) só com o servidor vazio: quando alguém entra, a geração pausa na hora para não
 * travar o jogo; quando o último sai e o servidor fica 2 minutos vazio, ela continua de onde parou.
 * O mundo normal (o mais pesado: gerar ali chegou a derrubar o servidor pelo Create) só gera de madrugada, entre
 * 1h e 7h de Brasília; fora disso, as outras dimensões (a Expedição, por exemplo) continuam com o servidor vazio.
 * Sem tarefa do Chunky, os comandos só deixam uma linha no log ("No tasks...").
 */
public class PreGeracao {
    private static final int VAZIO_PARA_CONTINUAR = 20 * 120, HORA_INICIO = 1, HORA_FIM = 7;
    private enum Modo { PAUSADO, SEM_MUNDO_NORMAL, TUDO }
    private static Modo modo = null;
    private static int vazio;
    private static int relogio;

    private static void rodar(MinecraftServer s, String cmd) {
        try { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), cmd); }
        catch (Exception e) { FrxWorld.LOG.warn("Pré-geração: {} falhou: {}", cmd, e.toString()); }
    }

    static boolean madrugada() {
        int h = java.time.ZonedDateTime.now(java.time.ZoneId.of("America/Sao_Paulo")).getHour();
        return h >= HORA_INICIO && h < HORA_FIM;
    }

    private static void aplicar(MinecraftServer s, Modo novo) {
        if (novo == modo) return;
        modo = novo;
        switch (novo) {
            case PAUSADO -> { FrxWorld.LOG.info("[pregeracao] jogador online: pausando o Chunky"); rodar(s, "chunky pause"); }
            case TUDO -> { FrxWorld.LOG.info("[pregeracao] servidor vazio de madrugada: gerando tudo, inclusive o mundo normal"); rodar(s, "chunky continue"); }
            case SEM_MUNDO_NORMAL -> {
                FrxWorld.LOG.info("[pregeracao] servidor vazio fora da madrugada: gerando só as outras dimensões");
                rodar(s, "chunky continue");
                rodar(s, "chunky pause minecraft:overworld");
            }
        }
    }

    @SubscribeEvent
    public void aoEntrar(PlayerEvent.PlayerLoggedInEvent ev) {
        // sempre manda pausar: uma tarefa nova (Expedição) pode ter começado enquanto já estava marcado como pausado
        if (ev.getEntity().getServer() != null) { modo = null; aplicar(ev.getEntity().getServer(), Modo.PAUSADO); }
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent ev) {
        if (ev.phase != TickEvent.Phase.END || ++relogio % 100 != 0) return;
        MinecraftServer s = ev.getServer();
        if (s.getPlayerCount() > 0) { vazio = 0; aplicar(s, Modo.PAUSADO); return; }
        vazio += 100;
        // logo depois de ligar o Chunky retoma tudo sozinho: o mundo normal pausa já, se não for madrugada
        if (modo == null && !madrugada()) { rodar(s, "chunky pause minecraft:overworld"); }
        if (vazio < VAZIO_PARA_CONTINUAR) { if (modo == null) modo = Modo.PAUSADO; return; }
        aplicar(s, madrugada() ? Modo.TUDO : Modo.SEM_MUNDO_NORMAL);
    }
}
