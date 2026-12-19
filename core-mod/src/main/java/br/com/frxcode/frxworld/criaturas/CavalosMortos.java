package br.com.frxcode.frxworld.criaturas;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;
import java.util.UUID;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Cavalo zumbi e cavalo esqueleto podem ser domados: o zumbi com carne podre, o esqueleto com osso, um por clique.
 * Funciona como a maçã no cavalo comum: cada item soma 10 de "paciência" e a chance de domar cresce a cada um
 * (em média 4 ou 5 itens). Domado, aceita sela e montaria como qualquer cavalo.
 *
 * Montarias de monstro (o Felsteed do Born in Chaos, que fica sem o cavaleiro): não têm dono no mod de origem.
 * O primeiro jogador que monta vira o dono (frx_montaria_dono, nos dados persistentes): ela passa a acompanhá-lo
 * entre mundos como as criaturas domadas (Fenda.donoDe), entra na pokébola dele, não ataca jogadores, não é alvo
 * de golens e guardas e não some nos refúgios. Montada por outra pessoa, derruba.
 */
public class CavalosMortos {
    public static final String DONO = "frx_montaria_dono", DONO_NOME = "frx_montaria_dono_nome";
    /** Monstros que servem de montaria. */
    private static final Set<String> MONTARIAS = Set.of("born_in_chaos_v1:riding_felsteed", "born_in_chaos_v1:riding_lords_felsteed");

    public static boolean montariaDeMonstro(Entity e) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return id != null && MONTARIAS.contains(id.toString());
    }

    /** Dono da montaria de monstro, ou null. */
    public static UUID donoMontaria(Entity e) {
        return e != null && e.getPersistentData().hasUUID(DONO) ? e.getPersistentData().getUUID(DONO) : null;
    }

    @SubscribeEvent
    public void aoMontar(EntityMountEvent ev) {
        if (!ev.isMounting() || ev.getLevel().isClientSide || !(ev.getEntityMounting() instanceof ServerPlayer p)) return;
        Entity m = ev.getEntityBeingMounted();
        if (m == null || !montariaDeMonstro(m)) return;
        UUID dono = donoMontaria(m);
        if (dono == null) {
            m.getPersistentData().putUUID(DONO, p.getUUID());
            m.getPersistentData().putString(DONO_NOME, p.getGameProfile().getName());
            m.getPersistentData().remove("frx_exp_extra");
            if (m instanceof Mob mob) { mob.setPersistenceRequired(); mob.setTarget(null); }
            p.sendSystemMessage(Component.literal("🐴 " + m.getDisplayName().getString() + " agora é a sua montaria: vai com você entre os mundos e cabe na sua pokébola.").withStyle(ChatFormatting.GREEN));
        } else if (!dono.equals(p.getUUID()) && !p.hasPermissions(2)) {
            ev.setCanceled(true);
            p.displayClientMessage(Component.literal("Essa montaria é de " + m.getPersistentData().getString(DONO_NOME) + ".").withStyle(ChatFormatting.RED), true);
        }
    }

    /** Montaria com dono não ataca jogadores e não vira alvo de golens, guardas e outros defensores. */
    @SubscribeEvent
    public void alvo(LivingChangeTargetEvent ev) {
        if (ev.getNewTarget() == null) return;
        if (donoMontaria(ev.getEntity()) != null && ev.getNewTarget() instanceof Player) { ev.setCanceled(true); return; }
        if (donoMontaria(ev.getNewTarget()) != null && !(ev.getEntity() instanceof Player)) ev.setCanceled(true);
    }

    @SubscribeEvent
    public void aoClicar(PlayerInteractEvent.EntityInteract ev) {
        if (!(ev.getTarget() instanceof AbstractHorse cavalo) || cavalo.isTamed() || cavalo.isBaby()) return;
        ItemStack mao = ev.getItemStack();
        boolean zumbi = cavalo instanceof ZombieHorse && mao.is(Items.ROTTEN_FLESH);
        boolean esqueleto = cavalo instanceof SkeletonHorse && mao.is(Items.BONE);
        if (!zumbi && !esqueleto) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.sidedSuccess(ev.getLevel().isClientSide));
        if (ev.getLevel().isClientSide || !(ev.getLevel() instanceof ServerLevel nivel)) return;
        Player p = ev.getEntity();
        if (!p.getAbilities().instabuild) mao.shrink(1);
        cavalo.modifyTemper(10);
        nivel.playSound(null, cavalo.blockPosition(), zumbi ? SoundEvents.ZOMBIE_HORSE_AMBIENT : SoundEvents.SKELETON_HORSE_AMBIENT, SoundSource.NEUTRAL, 1f, 1f);
        if (cavalo.getRandom().nextInt(cavalo.getMaxTemper()) < cavalo.getTemper()) {
            cavalo.tameWithName(p);
            nivel.sendParticles(ParticleTypes.HEART, cavalo.getX(), cavalo.getY() + 1.4, cavalo.getZ(), 7, 0.4, 0.4, 0.4, 0.02);
        } else {
            nivel.sendParticles(ParticleTypes.SMOKE, cavalo.getX(), cavalo.getY() + 1.4, cavalo.getZ(), 7, 0.4, 0.4, 0.4, 0.02);
        }
    }
}
