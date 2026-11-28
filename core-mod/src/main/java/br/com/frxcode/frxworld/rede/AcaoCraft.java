package br.com.frxcode.frxworld.rede;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente → servidor: aba Craftar da Mesa de Triagem (ver uma receita ou craftar N unidades dela). */
public record AcaoCraft(String receita, int acao, int quantas) {
    public static final int VER = 0, CRAFTAR = 1;

    public void codificar(FriendlyByteBuf b) { b.writeUtf(receita, 200); b.writeVarInt(acao); b.writeVarInt(quantas); }

    public static AcaoCraft decodificar(FriendlyByteBuf b) { return new AcaoCraft(b.readUtf(200), b.readVarInt(), b.readVarInt()); }

    public void tratar(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p == null || br.com.frxcode.frxworld.aventura.X1.emDuelo(p)) return;
        br.com.frxcode.frxworld.blocos.MesaTela.craft(p, this);
    }
}
