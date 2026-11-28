package br.com.frxcode.frxworld.blocos;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Mesa de Triagem: clique abre a tela (guardar, pesquisar e pegar dos baús em volta); Shift+clique guarda a mochila direto. */
public class BlocoTriagem extends Block {
    public BlocoTriagem(Properties propriedades) {
        super(propriedades);
    }

    // mochila (ou baú) em cima da mesa: o que entrar nela vai sozinho para os baús
    @Override
    @SuppressWarnings("deprecation")
    public void onPlace(BlockState estado, Level nivel, BlockPos pos, BlockState antigo, boolean movendo) {
        super.onPlace(estado, nivel, pos, antigo, movendo);
        if (!nivel.isClientSide) nivel.scheduleTick(pos, this, 20);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(BlockState estado, Level nivel, BlockPos pos, Block vizinho, BlockPos de, boolean movendo) {
        super.neighborChanged(estado, nivel, pos, vizinho, de, movendo);
        if (!nivel.isClientSide && de.equals(pos.above()) && !nivel.getBlockTicks().hasScheduledTick(pos, this)) nivel.scheduleTick(pos, this, 10);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(BlockState estado, ServerLevel nivel, BlockPos pos, RandomSource sorte) {
        int depois;
        try { depois = Triagem.automatico(nivel, pos); }
        catch (Exception e) { br.com.frxcode.frxworld.FrxWorld.LOG.warn("Mesa de Triagem automática em {}: {}", pos, e.toString()); depois = 200; }
        nivel.scheduleTick(pos, this, depois);
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState estado, Level nivel, BlockPos pos, Player jogador, InteractionHand mao, BlockHitResult hit) {
        if (mao != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!nivel.isClientSide && jogador instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) Triagem.triar(sp, pos, Triagem.INVENTARIO);   // atalho: guarda o inventário (sem a barra) direto
            else MesaTela.abrir(sp, pos);                               // tela: guardar, pesquisar e pegar
        }
        return InteractionResult.sidedSuccess(nivel.isClientSide);
    }
}
