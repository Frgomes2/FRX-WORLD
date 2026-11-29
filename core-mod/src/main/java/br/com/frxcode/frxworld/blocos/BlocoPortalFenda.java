package br.com.frxcode.frxworld.blocos;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * Véu do portal da Fenda (azul ou vermelho), como o do Nether: fino, brilhante, sem colisão e sem item.
 * Quem atravessa é tratado em reinos/Portais (mundo normal) e aventura/Fenda (portal de saída lá dentro).
 */
public class BlocoPortalFenda extends Block {
    private static final VoxelShape FORMA = Block.box(0, 0, 6, 16, 16, 10);
    private final boolean vermelho;

    public BlocoPortalFenda(boolean vermelho, Properties p) {
        super(p);
        this.vermelho = vermelho;
    }

    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }
    @Override public VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos p, BlockState s) { return ItemStack.EMPTY; }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
        if (r.nextInt(80) == 0)
            l.playLocalSound(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.4f, (vermelho ? 0.6f : 1.1f) + r.nextFloat() * 0.3f, false);
        Vector3f cor = vermelho ? new Vector3f(1f, 0.12f, 0.08f) : new Vector3f(0.25f, 0.6f, 1f);
        for (int i = 0; i < 2; i++) {
            double x = p.getX() + r.nextDouble(), y = p.getY() + r.nextDouble(), z = p.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.9;
            l.addParticle(new DustParticleOptions(cor, 0.9f + r.nextFloat() * 0.6f), x, y, z, 0, 0.02, 0);
        }
        if (r.nextInt(4) == 0)
            l.addParticle(vermelho ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, p.getX() + r.nextDouble(), p.getY() + r.nextDouble(), p.getZ() + 0.5, 0, 0.01, 0);
    }
}
