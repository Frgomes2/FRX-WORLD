package br.com.frxcode.frxworld.acesso;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.security.SecureRandom;

/**
 * Admin: /frx site codigo <nick> gera o código da conta do site para um jogador, mesmo fora do jogo
 * (para quem não consegue usar a tecla F9). Vale 30 minutos; o admin repassa o código ao jogador.
 */
public class CodigoSiteAdmin {
    private static final SecureRandom SORTE = new SecureRandom();
    private static final int MINUTOS = 30;

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("frx").requires(s -> s.hasPermission(2))
                .then(Commands.literal("site").then(Commands.literal("codigo").then(Commands.argument("nick", StringArgumentType.word())
                        .executes(ctx -> {
                            String nick = StringArgumentType.getString(ctx, "nick");
                            var perfil = ctx.getSource().getServer().getProfileCache().get(nick);
                            if (perfil.isEmpty()) { ctx.getSource().sendFailure(Component.literal("Não conheço o jogador " + nick + " (ele precisa ter entrado no servidor ao menos uma vez).")); return 0; }
                            String codigo = String.format("%06d", SORTE.nextInt(1_000_000));
                            JsonObject corpo = new JsonObject();
                            corpo.addProperty("uuid", perfil.get().getId().toString());
                            corpo.addProperty("codigo", codigo);
                            corpo.addProperty("minutos", MINUTOS);
                            PainelApi.enviarCodigoSite(corpo);
                            String nome = perfil.get().getName();
                            ctx.getSource().sendSuccess(() -> Component.literal("Código do site para " + nome + ": " + codigo + " (vale " + MINUTOS + " min). No site: Minha conta → Primeiro acesso, com o nick, o código e uma senha nova.")
                                    .withStyle(ChatFormatting.GOLD), true);
                            return 1;
                        })))));
    }
}
