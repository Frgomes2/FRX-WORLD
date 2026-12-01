package br.com.frxcode.frxworld.guerra;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.UUID;

/**
 * O herói do reino: dentro da Terra dos Reinos, o que vale é o nível do Castelo, não o personagem do mundo principal.
 * Todo dono com o mesmo Castelo tem a mesma vida, o mesmo ataque (com a mesma arma), a mesma armadura e a mesma velocidade.
 * Raça, talentos, runas, formas e o resto continuam no personagem, mas um multiplicador anula o efeito deles enquanto ele
 * estiver aqui (o mesmo truque do "kit igual" do X1). As habilidades do mundo principal ficam desligadas (X1.semHabilidades).
 */
public final class Heroi {
    private Heroi() {}

    private static UUID id(String n) { return UUID.nameUUIDFromBytes(("frxworld:heroi:" + n).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    private static final UUID VIDA = id("vida"), ATAQUE = id("ataque"), ARMADURA = id("armadura"), DUREZA = id("dureza"), VELOCIDADE = id("velocidade"),
            RITMO = id("ritmo"), FIRMEZA = id("firmeza");
    private static final MobEffect[] PROIBIDOS = {MobEffects.DAMAGE_RESISTANCE, MobEffects.REGENERATION, MobEffects.ABSORPTION, MobEffects.HEALTH_BOOST,
            MobEffects.DAMAGE_BOOST, MobEffects.MOVEMENT_SPEED, MobEffects.INVISIBILITY, MobEffects.JUMP, MobEffects.SLOW_FALLING, MobEffects.LEVITATION};

    /** Vida do herói: 10 corações no Castelo 1, mais 1 coração por nível (24 corações no 15). */
    public static double vida(int castelo) { return (20 + 2 * (Math.max(1, castelo) - 1)) * Ajustes.heroiVida; }
    /** Bônus de ataque do herói sobre a arma: 3% por nível de Castelo acima do 1. */
    public static double ataque(int castelo) { return (1 + 0.03 * (Math.max(1, castelo) - 1)) * Ajustes.heroiAtaque; }
    /** Maior dano que um golpe do herói pode causar (crítico incluído). */
    public static float tetoDeDano(ServerPlayer p) {
        AttributeInstance a = p.getAttribute(Attributes.ATTACK_DAMAGE);
        return (float) Math.max(4, (a == null ? 4 : a.getValue()) * 1.6 + 1);
    }

    /**
     * Uma vez por segundo, para quem está na Terra dos Reinos. Desde a 3.0.51 o jogador entra com a força inteira do
     * personagem (itens, raça, talentos, habilidades): aqui só se tira o voo, para a muralha continuar valendo, e se limpa
     * o multiplicador das versões de teste.
     */
    public static void ajustar(ServerPlayer p, int castelo) {
        limpar(p);
        if (p.isCreative() || p.isSpectator()) return;
        if (p.getAbilities().mayfly || p.getAbilities().flying) { p.getAbilities().mayfly = false; p.getAbilities().flying = false; p.onUpdateAbilities(); }
    }

    /**
     * Deixa o atributo num valor certo com um multiplicador que anula o resto.
     * alvo positivo: o valor final. alvo negativo: (base + o que os itens vestidos somam) × |alvo|.
     * Devolve true quando o multiplicador foi posto pela primeira vez.
     */
    private static boolean fixar(ServerPlayer p, Attribute atr, UUID id, double alvo, boolean correndo) {
        AttributeInstance at = p.getAttribute(atr);
        if (at == null) return false;
        AttributeModifier velho = at.getModifier(id);
        double fatorVelho = velho == null ? 0 : velho.getAmount();
        if (alvo < 0) {
            double soma = at.getBaseValue();
            for (EquipmentSlot s : EquipmentSlot.values())
                for (AttributeModifier m : p.getItemBySlot(s).getAttributeModifiers(s).get(atr))
                    if (m.getOperation() == AttributeModifier.Operation.ADDITION) soma += m.getAmount();
            alvo = Math.max(0, soma) * -alvo;
        }
        double atual = at.getValue() / (1 + fatorVelho);   // o valor sem o nosso multiplicador
        if (correndo && p.isSprinting()) atual /= 1.3;       // a corrida é do jogo: fica por cima
        double fator = atual <= 0.0001 || Math.abs(atual - alvo) < 0.01 * Math.max(1, alvo) ? 0 : Math.max(-0.999, alvo / atual - 1);
        if (Math.abs(fator - fatorVelho) < 0.0005) return false;
        at.removeModifier(id);
        if (fator != 0) at.addTransientModifier(new AttributeModifier(id, "FRX herói do reino", fator, AttributeModifier.Operation.MULTIPLY_TOTAL));
        return velho == null && fator != 0;
    }

    /** Fora da Terra dos Reinos (ou de volta ao inventário do mundo), o personagem é o de sempre. */
    public static void limpar(ServerPlayer p) {
        tirar(p, Attributes.MAX_HEALTH, VIDA); tirar(p, Attributes.ATTACK_DAMAGE, ATAQUE); tirar(p, Attributes.ARMOR, ARMADURA);
        tirar(p, Attributes.ARMOR_TOUGHNESS, DUREZA); tirar(p, Attributes.ATTACK_SPEED, RITMO); tirar(p, Attributes.KNOCKBACK_RESISTANCE, FIRMEZA);
        tirar(p, Attributes.MOVEMENT_SPEED, VELOCIDADE);
    }

    private static void tirar(ServerPlayer p, Attribute atr, UUID id) {
        AttributeInstance at = p.getAttribute(atr);
        if (at != null && at.getModifier(id) != null) at.removeModifier(id);
    }
}
