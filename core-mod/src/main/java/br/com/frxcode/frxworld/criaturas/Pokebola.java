package br.com.frxcode.frxworld.criaturas;

import br.com.frxcode.frxworld.FrxWorld;
import br.com.frxcode.frxworld.moedas.Banco;
import br.com.frxcode.frxworld.moedas.Moedas;
import br.com.frxcode.frxworld.rede.AbrirMenu;
import br.com.frxcode.frxworld.rede.AcaoMenu;
import br.com.frxcode.frxworld.rede.Rede;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Pokébola do FRX: jogue para capturar um bicho pacífico ou um bicho domado por você; jogue cheia para soltar onde cair.
 *  - Só se compra com o Treinador (NPC que o admin põe onde quiser: /frx pokebola treinador). No máximo 10 por jogador,
 *    cada uma mais cara que a anterior. Comprada, fica presa ao comprador: só ele joga, pega do chão e solta.
 *  - Domado pelo próprio dono (dragões inclusive): captura sempre. Selvagem pacífico (até 60 de vida): 60% de chance, mais até 30% com o bicho ferido.
 *    Domado por outra pessoa, monstros, aldeões, golens, NPCs, chefes e as criaturas do FRX: nunca. Nem dentro do terreno de outra pessoa.
 *  - Falhou: a pokébola cai no chão (só o dono pega). Não queima, não explode e não some com o tempo.
 *  - Depois de capturar, a pokébola fica presa ao bicho: clique direito solta ele na sua frente; clique de novo e ele
 *    volta para a pokébola, sem precisar jogar (precisa estar carregado e a até 96 blocos). Agachar + clique com ela
 *    "fora" desfaz o vínculo (o bicho fica solto de vez). Se o bicho morrer, a pokébola fica vazia e livre de novo.
 * Guardado no item: frx_dono, frx_dono_nome, frx_numero; cheia, frx_mob (dados completos da criatura) e frx_mob_nome;
 * com o bicho solto, frx_fora (UUID dele) e frx_fora_nome. No bicho solto: frx_pokebola_dono.
 */
public class Pokebola {
    private static final DeferredRegister<Item> ITENS = DeferredRegister.create(ForgeRegistries.ITEMS, FrxWorld.MOD_ID);
    private static final DeferredRegister<EntityType<?>> TIPOS = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, FrxWorld.MOD_ID);
    public static final RegistryObject<Item> POKEBOLA = ITENS.register("pokebola", ItemPokebola::new);
    public static final RegistryObject<EntityType<Lancada>> LANCADA = TIPOS.register("pokebola",
            () -> EntityType.Builder.<Lancada>of(Lancada::new, MobCategory.MISC).sized(0.25f, 0.25f).clientTrackingRange(4).updateInterval(10).build("pokebola"));

    public static void registrar(IEventBus modBus) { ITENS.register(modBus); TIPOS.register(modBus); }

    public static final int COMPRAR = 1, RECUPERAR = 2, MAXIMO = 10, VIDA_SELVAGEM = 60;
    /** Preço de cada pokébola, em cobre (100 = 1 ouro). */
    private static final long[] PRECO = {500, 1000, 2000, 4000, 8000, 16000, 25000, 35000, 50000, 75000};
    private static final String COMPRADAS = "frx_pokebolas", TAG_TREINADOR = "frx_treinador", PETSPHERE = "petcapturetool";

    // ------------------------------------------------------------------ item

    public static final class ItemPokebola extends Item {
        ItemPokebola() { super(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()); }

        @Override public boolean isFoil(ItemStack s) { return cheia(s) || vinculada(s); }

        /** Cópia antiga (o dono pediu outra ao Treinador) some de qualquer inventário; a válida, nas mãos do dono, atualiza o registro. */
        @Override
        public void inventoryTick(ItemStack s, Level nv, Entity quem, int slot, boolean naMao) {
            if (nv.isClientSide() || nv.getServer() == null || quem.tickCount % 20 != slot % 20) return;
            if (velha(nv.getServer(), s)) { apagarVelha(s, quem); return; }
            if (quem instanceof ServerPlayer p && ehDono(s, p) && quem.tickCount % 40 == slot % 20) espelhar(nv.getServer(), s);
        }

        /** Cópia antiga no chão some. */
        @Override
        public boolean onEntityItemUpdate(ItemStack s, ItemEntity it) {
            if (!it.level().isClientSide() && it.level().getServer() != null && it.tickCount % 20 == 0 && velha(it.level().getServer(), s)) {
                it.discard();
                return true;
            }
            return false;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level nv, Player p, InteractionHand mao) {
            ItemStack s = p.getItemInHand(mao);
            if (nv.isClientSide()) return InteractionResultHolder.success(s);
            if (!ehDono(s, p)) {
                p.displayClientMessage(Component.literal("Esta pokébola é de " + s.getOrCreateTag().getString("frx_dono_nome") + ". Só o dono pode usar.").withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(s);
            }
            if (nv.getServer() != null && velha(nv.getServer(), s)) { apagarVelha(s, p); return InteractionResultHolder.fail(ItemStack.EMPTY); }
            if (p instanceof ServerPlayer sp0 && nv instanceof ServerLevel snv0) {
                // cheia: solta o bicho na frente, sem jogar; ela fica presa a ele
                if (cheia(s)) { soltarNaFrente(snv0, s, sp0); p.getCooldowns().addCooldown(this, 15); return InteractionResultHolder.success(s); }
                // presa a um bicho que está solto: chama de volta (agachado: desfaz o vínculo)
                if (vinculada(s)) {
                    if (p.isShiftKeyDown()) desvincular(s, sp0);
                    else recolher(s, sp0);
                    p.getCooldowns().addCooldown(this, 15);
                    return InteractionResultHolder.success(s);
                }
            }
            // montado no próprio bicho (dragão, cavalo...): a pokébola vazia guarda a montaria direto, sem jogar
            if (!cheia(s) && p instanceof ServerPlayer sp && nv instanceof ServerLevel snv && p.getVehicle() instanceof Mob montaria
                    && ((montaria instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())) || p.getUUID().equals(CavalosMortos.donoMontaria(montaria)))) {
                p.stopRiding();
                capturar(snv, s, montaria, sp);
                p.getCooldowns().addCooldown(this, 20);
                return InteractionResultHolder.success(s);
            }
            Lancada b = new Lancada(nv, p);
            b.setItem(s.copy());
            b.shootFromRotation(p, p.getXRot(), p.getYRot(), 0f, 1.3f, 0.8f);
            nv.addFreshEntity(b);
            nv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6f, 0.7f);
            p.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.consume(ItemStack.EMPTY);
        }

        @Override
        public void appendHoverText(ItemStack s, Level nv, List<Component> l, TooltipFlag f) {
            CompoundTag t = s.getTag();
            if (t == null || !t.contains("frx_dono")) { l.add(Component.literal("Sem dono (compre com o Treinador).").withStyle(ChatFormatting.GRAY)); return; }
            l.add(Component.literal("Nº " + t.getInt("frx_numero") + " de " + t.getString("frx_dono_nome")).withStyle(ChatFormatting.GRAY));
            if (cheia(s)) {
                l.add(Component.literal("Dentro: " + t.getString("frx_mob_nome")).withStyle(ChatFormatting.GREEN));
                l.add(Component.literal("Clique direito: solta na sua frente.").withStyle(ChatFormatting.DARK_GRAY));
            } else if (vinculada(s)) {
                l.add(Component.literal("Fora: " + t.getString("frx_fora_nome")).withStyle(ChatFormatting.AQUA));
                l.add(Component.literal("Clique direito: chama de volta. Agachado: desfaz o vínculo.").withStyle(ChatFormatting.DARK_GRAY));
            } else {
                l.add(Component.literal("Vazia. Jogue num bicho pacífico ou num bicho seu. Montado no seu bicho (dragão, cavalo), clique com ela para guardar a montaria.").withStyle(ChatFormatting.DARK_GRAY));
                l.add(Component.literal("Só o dono pode usar.").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    public static boolean cheia(ItemStack s) { return s.hasTag() && s.getTag().contains("frx_mob"); }

    /** Presa a um bicho que está solto no mundo. */
    public static boolean vinculada(ItemStack s) { return s.hasTag() && s.getTag().hasUUID("frx_fora"); }

    private static boolean ehDono(ItemStack s, Player p) {
        CompoundTag t = s.getTag();
        return t != null && t.hasUUID("frx_dono") && t.getUUID("frx_dono").equals(p.getUUID());
    }

    private static UUID dono(ItemStack s) {
        CompoundTag t = s.getTag();
        return t != null && t.hasUUID("frx_dono") ? t.getUUID("frx_dono") : null;
    }

    // ------------------------------------------------------------------ projétil

    public static class Lancada extends ThrowableItemProjectile {
        public Lancada(EntityType<? extends Lancada> tipo, Level nv) { super(tipo, nv); }
        Lancada(Level nv, LivingEntity quem) { super(LANCADA.get(), quem, nv); }

        @Override protected Item getDefaultItem() { return POKEBOLA.get(); }

        @Override
        protected void onHit(HitResult r) {
            super.onHit(r);
            if (!(level() instanceof ServerLevel nv) || isRemoved()) return;
            ItemStack bola = getItem().copy();
            ServerPlayer dono = getOwner() instanceof ServerPlayer sp ? sp : null;
            Vec3 onde = r.getLocation();
            if (cheia(bola)) soltar(nv, bola, onde, dono);
            else if (r.getType() == HitResult.Type.ENTITY && dono != null) capturar(nv, bola, ((EntityHitResult) r).getEntity(), dono);
            cair(nv, bola, onde);
            discard();
        }
    }

    /** A pokébola volta ao chão: só o dono pega, não queima, não explode e não some. */
    private static void cair(ServerLevel nv, ItemStack bola, Vec3 onde) {
        ItemEntity it = new ItemEntity(nv, onde.x, onde.y + 0.2, onde.z, bola);
        UUID d = dono(bola);
        if (d != null) it.setTarget(d);
        it.setUnlimitedLifetime();
        it.setInvulnerable(true);
        it.setPickUpDelay(10);
        it.setDeltaMovement(0, 0.15, 0);
        nv.addFreshEntity(it);
    }

    /** Motivo de não poder capturar (null = pode). */
    private static String recusa(Entity e, ServerPlayer p) {
        if (!(e instanceof Mob m) || e instanceof Player) return "Isso não cabe numa pokébola.";
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        if (id != null && (id.getNamespace().equals(FrxWorld.MOD_ID) || id.getNamespace().equals("easy_npc")))
            return "Essa criatura é poderosa demais para a pokébola.";
        for (String t : e.getTags()) if (t.startsWith("frx_")) return "Essa criatura não pode ser capturada.";
        if (e.getPersistentData().contains("frx_papel") || e instanceof AbstractVillager || e instanceof AbstractGolem)
            return "Aldeões, golens e NPCs não entram na pokébola.";
        if (!br.com.frxcode.frxworld.protecao.Terrenos.podeUsar(p, e.blockPosition())) return "Esse bicho está no terreno de outra pessoa.";
        if (e.getPersistentData().hasUUID("frx_pokebola_dono") && !e.getPersistentData().getUUID("frx_pokebola_dono").equals(p.getUUID()))
            return "Esse bicho é da pokébola de outra pessoa.";
        // montaria de monstro (Felsteed) que o jogador montou primeiro: é dele
        java.util.UUID montaria = CavalosMortos.donoMontaria(e);
        if (montaria != null) return montaria.equals(p.getUUID()) ? null : "Essa montaria tem dono.";
        // domado pelo próprio jogador (inclusive dragões e outras feras domáveis): sempre cabe
        if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) return o.getOwnerUUID().equals(p.getUUID()) ? null : "Esse bicho tem dono.";
        if (e.getType().is(Tags.EntityTypes.BOSSES)) return "Essa criatura é poderosa demais para a pokébola.";
        if (e instanceof Enemy || e.getType().getCategory() == MobCategory.MONSTER) return "A pokébola só serve para bichos pacíficos (ou domados por você).";
        if (m.getMaxHealth() > VIDA_SELVAGEM) return "Esse bicho é grande demais: dome ele primeiro.";
        return null;
    }

    /** Bichos grandes (dragões do Ice and Fire e outros) têm o corpo em várias partes: a bola acerta a parte, não o bicho. */
    private static Entity principal(Entity e) {
        if (e instanceof net.minecraftforge.entity.PartEntity<?> pe && pe.getParent() != null) return pe.getParent();
        if (!(e instanceof Mob)) {
            try {
                Object pai = e.getClass().getMethod("getParent").invoke(e);
                if (pai instanceof Entity pe2) return pe2;
            } catch (Throwable ignorado) { }
        }
        return e;
    }

    private static void capturar(ServerLevel nv, ItemStack bola, Entity alvo, ServerPlayer p) {
        Entity e = principal(alvo);
        String nao = recusa(e, p);
        if (nao != null) {
            FrxWorld.LOG.info("Pokébola: {} não capturou {} ({}): {}", p.getGameProfile().getName(), ForgeRegistries.ENTITY_TYPES.getKey(e.getType()), e.getClass().getSimpleName(), nao);
            p.displayClientMessage(Component.literal(nao).withStyle(ChatFormatting.RED), true);
            return;
        }
        Mob m = (Mob) e;
        boolean meu = (e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID())) || p.getUUID().equals(CavalosMortos.donoMontaria(e));
        double chance = meu ? 1 : 0.6 + 0.3 * (1 - m.getHealth() / Math.max(1, m.getMaxHealth()));
        if (ThreadLocalRandom.current().nextDouble() >= chance) {
            nv.sendParticles(ParticleTypes.SMOKE, e.getX(), e.getY() + 0.5, e.getZ(), 15, 0.3, 0.3, 0.3, 0.02);
            nv.playSound(null, e.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.6f, 1.2f);
            p.displayClientMessage(Component.literal("Escapou! (" + Math.round(chance * 100) + "% de chance)").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        e.ejectPassengers();
        e.stopRiding();
        CompoundTag dados = new CompoundTag();
        if (!e.save(dados)) { p.displayClientMessage(Component.literal("Não consegui guardar esse bicho.").withStyle(ChatFormatting.RED), true); return; }
        String nome = e.getDisplayName().getString();
        CompoundTag t = bola.getOrCreateTag();
        t.put("frx_mob", dados);
        t.putString("frx_mob_nome", nome);
        bola.setHoverName(Component.literal("Pokébola: " + nome).withStyle(s -> s.withItalic(false)));
        nv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 0.5, e.getZ(), 25, 0.3, 0.4, 0.3, 0.05);
        nv.playSound(null, e.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.6f);
        e.discard();
        p.displayClientMessage(Component.literal("✦ " + nome + " foi capturado!").withStyle(ChatFormatting.GREEN), true);
    }

    private static Entity soltar(ServerLevel nv, ItemStack bola, Vec3 onde, ServerPlayer p) {
        CompoundTag t = bola.getOrCreateTag();
        CompoundTag dados = t.getCompound("frx_mob").copy();
        dados.remove("UUID");   // nasce com identidade nova (evita duplicar se algo der errado)
        Entity e = EntityType.loadEntityRecursive(dados, nv, x -> { x.moveTo(onde.x, onde.y, onde.z, x.getYRot(), x.getXRot()); return x; });
        if (e == null) {
            if (p != null) p.displayClientMessage(Component.literal("Não consegui soltar o bicho aqui. Tente em outro lugar.").withStyle(ChatFormatting.RED), true);
            return null;
        }
        nv.addFreshEntity(e);
        t.remove("frx_mob");
        t.remove("frx_mob_nome");
        bola.resetHoverName();
        nv.sendParticles(ParticleTypes.CLOUD, onde.x, onde.y + 0.5, onde.z, 20, 0.4, 0.4, 0.4, 0.02);
        nv.playSound(null, BlockPos.containing(onde), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 0.8f, 0.8f);
        return e;
    }

    /** Clique com a pokébola cheia: solta o bicho uns passos à frente (onde o olhar bate) e a pokébola fica presa a ele. */
    private static void soltarNaFrente(ServerLevel nv, ItemStack bola, ServerPlayer p) {
        Vec3 olho = p.getEyePosition(), dir = p.getLookAngle();
        net.minecraft.world.phys.BlockHitResult r = nv.clip(new net.minecraft.world.level.ClipContext(olho, olho.add(dir.scale(6)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        Vec3 onde = r.getType() == HitResult.Type.MISS ? olho.add(dir.scale(3)) : r.getLocation().subtract(dir.scale(0.6));
        String nome = bola.getOrCreateTag().getString("frx_mob_nome");
        Entity e = soltar(nv, bola, onde, p);
        if (e == null) return;
        CompoundTag t = bola.getOrCreateTag();
        t.putUUID("frx_fora", e.getUUID());
        t.putString("frx_fora_nome", nome);
        bola.setHoverName(Component.literal("Pokébola: " + nome + " (fora)").withStyle(x -> x.withItalic(false)));
        e.getPersistentData().putUUID("frx_pokebola_dono", p.getUUID());
        p.displayClientMessage(Component.literal("✦ Vai, " + nome + "! Clique de novo com a pokébola para chamar de volta.").withStyle(ChatFormatting.GREEN), true);
    }

    private static Entity acharSolto(ServerPlayer p, UUID id) {
        for (ServerLevel l : p.server.getAllLevels()) { Entity e = l.getEntity(id); if (e != null) return e; }
        return null;
    }

    /** Clique com a pokébola presa: o bicho volta para dentro (sem chance de escapar). */
    private static void recolher(ItemStack bola, ServerPlayer p) {
        CompoundTag t = bola.getOrCreateTag();
        String nome = t.getString("frx_fora_nome");
        Entity e = acharSolto(p, t.getUUID("frx_fora"));
        if (e == null || !e.isAlive()) {
            p.displayClientMessage(Component.literal(nome + " não está por perto (precisa estar num lugar carregado). Agache e clique para desfazer o vínculo.").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (e.level() != p.level() || e.distanceToSqr(p) > 96 * 96) {
            p.displayClientMessage(Component.literal(nome + " está longe demais para voltar (até 96 blocos).").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        e.ejectPassengers();
        e.stopRiding();
        e.getPersistentData().remove("frx_pokebola_dono");
        CompoundTag dados = new CompoundTag();
        if (!e.save(dados)) { p.displayClientMessage(Component.literal("Não consegui guardar esse bicho.").withStyle(ChatFormatting.RED), true); return; }
        t.put("frx_mob", dados);
        t.putString("frx_mob_nome", nome);
        t.remove("frx_fora");
        t.remove("frx_fora_nome");
        bola.setHoverName(Component.literal("Pokébola: " + nome).withStyle(x -> x.withItalic(false)));
        ServerLevel nv = (ServerLevel) e.level();
        nv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 0.5, e.getZ(), 25, 0.3, 0.4, 0.3, 0.05);
        nv.playSound(null, e.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.6f);
        e.discard();
        p.displayClientMessage(Component.literal("✦ " + nome + " voltou para a pokébola.").withStyle(ChatFormatting.GREEN), true);
    }

    private static void desvincular(ItemStack bola, ServerPlayer p) {
        CompoundTag t = bola.getOrCreateTag();
        String nome = t.getString("frx_fora_nome");
        Entity e = acharSolto(p, t.getUUID("frx_fora"));
        if (e != null) e.getPersistentData().remove("frx_pokebola_dono");
        t.remove("frx_fora");
        t.remove("frx_fora_nome");
        bola.resetHoverName();
        p.displayClientMessage(Component.literal("Vínculo desfeito: " + nome + " fica solto. A pokébola está vazia.").withStyle(ChatFormatting.GRAY), true);
    }

    /** Bicho solto de uma pokébola morreu: a pokébola do dono (se ele estiver no jogo) fica vazia e livre. */
    @SubscribeEvent
    public void bichoMorreu(net.minecraftforge.event.entity.living.LivingDeathEvent ev) {
        Entity e = ev.getEntity();
        if (e.level().isClientSide() || !e.getPersistentData().hasUUID("frx_pokebola_dono") || e.getServer() == null) return;
        UUID idDono = e.getPersistentData().getUUID("frx_pokebola_dono");
        esquecerSolto(e.getServer(), idDono, e.getUUID());
        ServerPlayer dono = e.getServer().getPlayerList().getPlayer(idDono);
        if (dono == null) return;
        for (int i = 0; i < dono.getInventory().getContainerSize(); i++) {
            ItemStack s = dono.getInventory().getItem(i);
            if (!s.is(POKEBOLA.get()) || !vinculada(s) || !s.getTag().getUUID("frx_fora").equals(e.getUUID())) continue;
            String nome = s.getTag().getString("frx_fora_nome");
            s.getTag().remove("frx_fora");
            s.getTag().remove("frx_fora_nome");
            s.resetHoverName();
            dono.displayClientMessage(Component.literal("✝ " + nome + " morreu. A pokébola está vazia de novo.").withStyle(ChatFormatting.RED), false);
        }
    }

    // ------------------------------------------------------------------ Treinador (vendedor)

    private static int compradas(ServerPlayer p) { return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt(COMPRADAS); }

    private static void compradas(ServerPlayer p, int n) {
        CompoundTag raiz = p.getPersistentData();
        if (!raiz.contains(Player.PERSISTED_NBT_TAG)) raiz.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        raiz.getCompound(Player.PERSISTED_NBT_TAG).putInt(COMPRADAS, n);
    }

    private static boolean pagar(ServerPlayer p, long valor) {
        long bolsa = Moedas.contar(p), banco = Banco.saldo(p);
        if (bolsa + banco < valor) return false;
        long daBolsa = Math.min(bolsa, valor);
        if (daBolsa > 0 && !Moedas.cobrar(p, daBolsa)) return false;
        if (valor - daBolsa > 0) Banco.definirSaldo(p, banco - (valor - daBolsa));
        return true;
    }

    private static ItemStack nova(ServerPlayer p, int numero) {
        ItemStack s = new ItemStack(POKEBOLA.get());
        CompoundTag t = s.getOrCreateTag();
        t.putUUID("frx_dono", p.getUUID());
        t.putString("frx_dono_nome", p.getGameProfile().getName());
        t.putInt("frx_numero", numero);
        t.putInt("frx_versao", versaoAtual(p.server, p.getUUID(), numero));
        return s;
    }

    // ------------------------------------------------------------------ registro: para o Treinador devolver pokébola perdida

    /**
     * frx_pokebolas.json: dono → número → {v: versão, h: assinatura do conteúdo, mob: SNBT da criatura, mobNome, fora: UUID do bicho solto, foraNome}.
     * Cada pokébola leva frx_versao; quando o dono pede de volta uma que não está com ele, a versão sobe e a cópia antiga
     * deixa de valer (some ao ser tocada, aberta num baú, pega do chão ou usada).
     */
    private static com.google.gson.JsonObject registro;

    private static java.nio.file.Path arqRegistro(net.minecraft.server.MinecraftServer s) {
        return s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("frx_pokebolas.json");
    }

    private static com.google.gson.JsonObject registro(net.minecraft.server.MinecraftServer s) {
        if (registro == null) {
            registro = new com.google.gson.JsonObject();
            try {
                java.nio.file.Path a = arqRegistro(s);
                if (java.nio.file.Files.exists(a)) registro = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(a, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception ex) { FrxWorld.LOG.warn("Pokébolas: registro ilegível: {}", ex.toString()); }
        }
        return registro;
    }

    private static void gravarRegistro(net.minecraft.server.MinecraftServer s) {
        try { java.nio.file.Files.writeString(arqRegistro(s), registro(s).toString(), java.nio.charset.StandardCharsets.UTF_8); }
        catch (Exception ex) { FrxWorld.LOG.warn("Pokébolas: não gravei o registro: {}", ex.toString()); }
    }

    private static com.google.gson.JsonObject entrada(net.minecraft.server.MinecraftServer s, UUID dono, int numero, boolean criar) {
        com.google.gson.JsonObject r = registro(s);
        String k = dono.toString();
        if (!r.has(k)) { if (!criar) return null; r.add(k, new com.google.gson.JsonObject()); }
        com.google.gson.JsonObject d = r.getAsJsonObject(k);
        String n = String.valueOf(numero);
        if (!d.has(n)) { if (!criar) return null; d.add(n, new com.google.gson.JsonObject()); }
        return d.getAsJsonObject(n);
    }

    private static int versaoAtual(net.minecraft.server.MinecraftServer s, UUID dono, int numero) {
        com.google.gson.JsonObject e = entrada(s, dono, numero, false);
        return e != null && e.has("v") ? e.get("v").getAsInt() : 0;
    }

    /** Cópia de uma pokébola que o dono já pediu de volta ao Treinador. */
    static boolean velha(net.minecraft.server.MinecraftServer s, ItemStack st) {
        UUID d = dono(st);
        return d != null && st.getTag().getInt("frx_versao") < versaoAtual(s, d, st.getTag().getInt("frx_numero"));
    }

    private static void apagarVelha(ItemStack st, Entity quem) {
        String nome = st.getTag().getString("frx_dono_nome");
        int n = st.getTag().getInt("frx_numero");
        st.setCount(0);
        if (quem instanceof ServerPlayer p)
            p.displayClientMessage(Component.literal("A pokébola nº " + n + " de " + nome + " se desfez: o dono pegou outra com o Treinador.").withStyle(ChatFormatting.GRAY), true);
    }

    /** Guarda no registro o que a pokébola tem agora (só regrava quando muda). */
    private static void espelhar(net.minecraft.server.MinecraftServer s, ItemStack st) {
        CompoundTag t = st.getTag();
        UUID d = dono(st);
        if (d == null) return;
        String h = cheia(st) ? "M" + t.getCompound("frx_mob").hashCode() : vinculada(st) ? "F" + t.getUUID("frx_fora") : "V";
        com.google.gson.JsonObject e = entrada(s, d, t.getInt("frx_numero"), true);
        if (e.has("h") && e.get("h").getAsString().equals(h)) return;
        e.addProperty("h", h);
        e.remove("mob"); e.remove("mobNome"); e.remove("fora"); e.remove("foraNome");
        if (cheia(st)) { e.addProperty("mob", t.getCompound("frx_mob").toString()); e.addProperty("mobNome", t.getString("frx_mob_nome")); }
        else if (vinculada(st)) { e.addProperty("fora", t.getUUID("frx_fora").toString()); e.addProperty("foraNome", t.getString("frx_fora_nome")); }
        gravarRegistro(s);
    }

    /** O bicho solto morreu: a pokébola dele, onde estiver, fica vazia também no registro. */
    private static void esquecerSolto(net.minecraft.server.MinecraftServer s, UUID dono, UUID bicho) {
        com.google.gson.JsonObject r = registro(s);
        if (!r.has(dono.toString())) return;
        boolean mudou = false;
        for (java.util.Map.Entry<String, com.google.gson.JsonElement> x : r.getAsJsonObject(dono.toString()).entrySet()) {
            com.google.gson.JsonObject e = x.getValue().getAsJsonObject();
            if (e.has("fora") && e.get("fora").getAsString().equals(bicho.toString())) { e.remove("fora"); e.remove("foraNome"); e.addProperty("h", "V"); mudou = true; }
        }
        if (mudou) gravarRegistro(s);
    }

    /** A pokébola nº {@code n} válida que está no inventário do jogador, ou null. */
    private static ItemStack comigo(ServerPlayer p, int n) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(POKEBOLA.get()) && ehDono(s, p) && s.getTag().getInt("frx_numero") == n && !velha(p.server, s)) return s;
        }
        return null;
    }

    /** Devolve a pokébola nº n que não está com o dono: a cópia antiga deixa de valer e a nova sai com o que o registro guardou. */
    private static String recuperar(ServerPlayer p, int n) {
        if (n < 1 || n > compradas(p)) return "Você não tem a pokébola nº " + n + ".";
        if (comigo(p, n) != null) return "A pokébola nº " + n + " já está com você.";
        com.google.gson.JsonObject e = entrada(p.server, p.getUUID(), n, true);
        int v = (e.has("v") ? e.get("v").getAsInt() : 0) + 1;
        e.addProperty("v", v);
        ItemStack s = nova(p, n);
        CompoundTag t = s.getTag();
        t.putInt("frx_versao", v);
        String nome = "";
        if (e.has("mob")) {
            try {
                t.put("frx_mob", net.minecraft.nbt.TagParser.parseTag(e.get("mob").getAsString()));
                nome = e.get("mobNome").getAsString();
                t.putString("frx_mob_nome", nome);
                s.setHoverName(Component.literal("Pokébola: " + nome).withStyle(x -> x.withItalic(false)));
            } catch (Exception ex) { FrxWorld.LOG.warn("Pokébolas: não li o bicho guardado de {} nº {}: {}", p.getGameProfile().getName(), n, ex.toString()); }
        } else if (e.has("fora")) {
            nome = e.get("foraNome").getAsString();
            t.putUUID("frx_fora", UUID.fromString(e.get("fora").getAsString()));
            t.putString("frx_fora_nome", nome);
            s.setHoverName(Component.literal("Pokébola: " + nome + " (fora)").withStyle(x -> x.withItalic(false)));
        }
        gravarRegistro(p.server);
        if (!p.getInventory().add(s)) p.drop(s, false);
        FrxWorld.LOG.info("Pokébola: {} pegou de volta a nº {} (versão {}{}).", p.getGameProfile().getName(), n, v, nome.isEmpty() ? "" : ", com " + nome);
        p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 1f);
        return "Pokébola nº " + n + " de volta" + (nome.isEmpty() ? "." : ", com " + nome + ".") + " A antiga se desfaz onde estiver.";
    }

    /** Baú, mochila ou outro container aberto: cópias antigas de pokébola somem lá dentro. */
    @SubscribeEvent
    public void abriuContainer(net.minecraftforge.event.entity.player.PlayerContainerEvent.Open ev) {
        if (!(ev.getEntity() instanceof ServerPlayer p)) return;
        for (net.minecraft.world.inventory.Slot sl : ev.getContainer().slots) {
            ItemStack s = sl.getItem();
            if (s.is(POKEBOLA.get()) && velha(p.server, s)) sl.set(ItemStack.EMPTY);
        }
    }

    private static void abrir(ServerPlayer p, Entity npc, String msg, boolean ok) {
        int n = compradas(p);
        CompoundTag d = new CompoundTag();
        net.minecraft.nbt.ListTag bolas = new net.minecraft.nbt.ListTag();
        for (int i = 1; i <= n; i++) {
            ItemStack minha = comigo(p, i);
            if (minha != null) espelhar(p.server, minha);
            com.google.gson.JsonObject e = entrada(p.server, p.getUUID(), i, false);
            CompoundTag b = new CompoundTag();
            b.putInt("n", i);
            b.putBoolean("comigo", minha != null);
            if (e == null || !e.has("h")) b.putString("estado", "?");
            else if (e.has("mob")) { b.putString("estado", "cheia"); b.putString("nome", e.get("mobNome").getAsString()); }
            else if (e.has("fora")) { b.putString("estado", "fora"); b.putString("nome", e.get("foraNome").getAsString()); }
            else b.putString("estado", "vazia");
            bolas.add(b);
        }
        d.put("bolas", bolas);
        d.putInt("npc", npc.getId());
        d.putInt("compradas", n);
        d.putInt("maximo", MAXIMO);
        d.putLong("preco", n < MAXIMO ? PRECO[n] : 0);
        d.putLong("dinheiro", Moedas.contar(p) + Banco.saldo(p));
        d.putString("msg", msg);
        d.putBoolean("ok", ok);
        Rede.CANAL.send(PacketDistributor.PLAYER.with(() -> p), new AbrirMenu("pokebola", d));
    }

    public static void acao(ServerPlayer p, AcaoMenu a) {
        Entity npc = p.level().getEntity(a.npc());
        if (npc == null || !npc.getTags().contains(TAG_TREINADOR) || npc.distanceToSqr(p) > 144) return;
        if (a.acao() == RECUPERAR) { String m = recuperar(p, (int) a.valor()); abrir(p, npc, m, m.startsWith("Pokébola nº")); return; }
        if (a.acao() != COMPRAR) { abrir(p, npc, "", false); return; }
        int n = compradas(p);
        if (n >= MAXIMO) { abrir(p, npc, "Você já comprou as " + MAXIMO + " pokébolas a que tem direito.", false); return; }
        if (!pagar(p, PRECO[n])) { abrir(p, npc, "Faltam moedas: custa " + Moedas.texto(PRECO[n]) + ".", false); return; }
        compradas(p, n + 1);
        ItemStack s = nova(p, n + 1);
        if (!p.getInventory().add(s)) p.drop(s, false);
        p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 1f);
        abrir(p, npc, "Pokébola nº " + (n + 1) + " é sua. Só você pode usar.", true);
    }

    /**
     * Clique com a pokébola vazia num bicho seu (domado por você ou montaria sua): guarda direto, sem jogar.
     * Alguns mods (grifos e borboletas do Mythic Mounts, hipogrifos do Ice and Fire) ignoram projéteis do próprio
     * dono, e a pokébola jogada passava por eles sem acertar.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void guardarNaMao(PlayerInteractEvent.EntityInteract ev) {
        ItemStack s = ev.getItemStack();
        if (!s.is(POKEBOLA.get()) || cheia(s) || vinculada(s)) return;
        Entity alvo = principal(ev.getTarget());
        boolean meu = (alvo instanceof OwnableEntity o && ev.getEntity().getUUID().equals(o.getOwnerUUID())) || ev.getEntity().getUUID().equals(CavalosMortos.donoMontaria(alvo));
        if (!meu) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.sidedSuccess(ev.getLevel().isClientSide));
        if (!(ev.getEntity() instanceof ServerPlayer p) || !(ev.getLevel() instanceof ServerLevel nv) || ev.getHand() != InteractionHand.MAIN_HAND) return;
        if (!ehDono(s, p)) { p.displayClientMessage(Component.literal("Esta pokébola é de " + s.getOrCreateTag().getString("frx_dono_nome") + ". Só o dono pode usar.").withStyle(ChatFormatting.RED), true); return; }
        capturar(nv, s, alvo, p);
        p.getCooldowns().addCooldown(s.getItem(), 20);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void falar(PlayerInteractEvent.EntityInteract ev) {
        if (!ev.getTarget().getTags().contains(TAG_TREINADOR)) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.SUCCESS);
        if (ev.getHand() == InteractionHand.MAIN_HAND && ev.getEntity() instanceof ServerPlayer p) abrir(p, ev.getTarget(), "", false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void falarEspecifico(PlayerInteractEvent.EntityInteractSpecific ev) {
        if (!ev.getTarget().getTags().contains(TAG_TREINADOR)) return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** A Esfera Portátil de Pets foi aposentada: não captura mais nada, mas ainda solta o que já tinha dentro. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void esferaAposentada(AttackEntityEvent ev) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(ev.getEntity().getMainHandItem().getItem());
        if (id == null || !id.getNamespace().equals(PETSPHERE)) return;
        ev.setCanceled(true);
        ev.getEntity().displayClientMessage(Component.literal("A Esfera Portátil foi aposentada: use a Pokébola do Treinador. Ela ainda solta o bicho que já está dentro.")
                .withStyle(ChatFormatting.YELLOW), true);
    }

    private static Villager treinador(ServerLevel nv, Vec3 pos, float giro) {
        Villager v = EntityType.VILLAGER.create(nv);
        if (v == null) return null;
        v.moveTo(pos.x, pos.y, pos.z, giro, 0);
        v.setNoAi(true);
        v.setInvulnerable(true);
        v.setSilent(true);
        v.setPersistenceRequired();
        v.addTag(TAG_TREINADOR);
        v.setCustomName(Component.literal("Treinador de Criaturas").withStyle(ChatFormatting.GOLD));
        v.setCustomNameVisible(true);
        v.setYHeadRot(giro);
        nv.addFreshEntity(v);
        return v;
    }

    @SubscribeEvent
    public void comandos(RegisterCommandsEvent ev) {
        ev.getDispatcher().register(Commands.literal("frx").requires(s -> s.hasPermission(2))
                .then(Commands.literal("pokebola")
                        .then(Commands.literal("treinador").executes(ctx -> {
                            ServerPlayer adm = ctx.getSource().getPlayerOrException();
                            Villager v = treinador(adm.serverLevel(), adm.position(), adm.getYRot() + 180);
                            ctx.getSource().sendSuccess(() -> Component.literal(v == null ? "Não consegui criar o Treinador." : "Treinador de Criaturas criado aqui."), true);
                            return 1;
                        }))
                        .then(Commands.literal("tirartreinador").executes(ctx -> {
                            ServerPlayer adm = ctx.getSource().getPlayerOrException();
                            int n = 0;
                            for (Entity e : adm.serverLevel().getEntities((Entity) null, adm.getBoundingBox().inflate(6), x -> x.getTags().contains(TAG_TREINADOR))) { e.discard(); n++; }
                            final int k = n;
                            ctx.getSource().sendSuccess(() -> Component.literal(k + " Treinador(es) removido(s)."), true);
                            return 1;
                        }))
                        .then(Commands.literal("devolver").then(Commands.argument("jogador", EntityArgument.player()).executes(ctx -> {
                            ServerPlayer alvo = EntityArgument.getPlayer(ctx, "jogador");
                            ItemStack s = nova(alvo, Math.max(1, compradas(alvo)));
                            if (!alvo.getInventory().add(s)) alvo.drop(s, false);
                            ctx.getSource().sendSuccess(() -> Component.literal("Pokébola devolvida a " + alvo.getGameProfile().getName() + " (não conta no limite)."), true);
                            return 1;
                        })))));
    }
}
