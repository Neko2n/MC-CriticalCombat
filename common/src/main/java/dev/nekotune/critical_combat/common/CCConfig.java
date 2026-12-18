package dev.nekotune.critical_combat.common;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CCConfig {

        /** Registered as {@code ModConfig.Type.COMMON} */
        public static final ModConfigSpec SPEC;

        /** Whether or not weapon types should be procedurally assigned. */
        public static final ModConfigSpec.BooleanValue PROCEDURAL_WEAPON_TYPES;

        /** The speed threshold (upper-bound) for weapons to be two-handed. */
        public static final ModConfigSpec.ConfigValue<Double> TWO_HANDED_SPEED;

        /**
         * The amount of "heat" you gain with each successful hit (damage % for LIGHT
         * weapons)
         */
        public static final ModConfigSpec.ConfigValue<Double> HEAT_PER_HIT;

        /**
         * The rate per second at which your "heat" drains (damage % for LIGHT weapons)
         */
        public static final ModConfigSpec.ConfigValue<Double> HEAT_DRAIN;

        /** The % of damage LIGHT-type weapons deal when at 0 heat. */
        public static final ModConfigSpec.ConfigValue<Double> HEAT_DAMAGE_SCALE;

        /** Whether heat should reset when you take damage. */
        public static final ModConfigSpec.BooleanValue HEAT_RESETS_ON_HURT;

        /**
         * The number of seconds after attacking that durability loss from attacks
         * should be disabled.
         */
        public static final ModConfigSpec.ConfigValue<Double> COMBAT_WEAR_COOLDOWN;

        /** Whether you should be able to attack during your attack cooldown. */
        public static final ModConfigSpec.BooleanValue CAN_ATTACK_ON_COOLDOWN;

        /** Whether sounds should play when swinging weapons */
        public static final ModConfigSpec.BooleanValue SWING_SOUNDS;

        /** Whether swinging weapons should play a particle animation */
        public static final ModConfigSpec.BooleanValue SWING_PARTICLES;

        /** Whether sounds should play when hitting enemies with weapons */
        public static final ModConfigSpec.BooleanValue HIT_SOUNDS;

        /** Whether hitting enemies with weapons should spawn particles */
        public static final ModConfigSpec.BooleanValue HIT_PARTICLES;

        /** Whether the offhand should be prioritized over blocking with weapons */
        public static final ModConfigSpec.BooleanValue WEAPON_BLOCK_PRIORITIZE_OFFHAND;

        /** Whether you should be able to block explosions with weapons */
        public static final ModConfigSpec.BooleanValue WEAPONS_BLOCK_EXPLOSIONS;

        /** How long you should be able to hold down block with a weapon */
        public static final ModConfigSpec.ConfigValue<Double> WEAPON_BLOCK_TIMER;

        /** How long you should be able to hold down block with a shield */
        public static final ModConfigSpec.ConfigValue<Double> SHIELD_BLOCK_TIMER;

        /** The cooldown placed on your item, in seconds, after a weak block */
        public static final ModConfigSpec.ConfigValue<Double> BLOCK_COOLDOWN_WEAK;

        /** The cooldown placed on your item, in seconds, when your block is broken */
        public static final ModConfigSpec.ConfigValue<Double> BLOCK_COOLDOWN_BROKEN;

        /** Whether axes should disable blocking, or only HEAVY-type weapons */
        public static final ModConfigSpec.BooleanValue AXES_DISABLE_BLOCKING;

        /** Whether items which deal upwards knockback (shovels) should "scoop" */
        public static final ModConfigSpec.BooleanValue TOGGLE_SCOOP_ANIMATION;

        /** Whether heavy weapons always disable block, or only when charged */
        public static final ModConfigSpec.BooleanValue HEAVY_ALWAYS_DISABLES_BLOCK;

        /** How much knockback scales with the charge of a heavy attack */
        public static final ModConfigSpec.ConfigValue<Double> HEAVY_KNOCKBACK_SCALE;

        /** How much slower the player is while charging a heavy attack */
        public static final ModConfigSpec.ConfigValue<Double> HEAVY_CHARGE_SLOWDOWN;

        /** Whether you can sprint while charging a heavy attack */
        public static final ModConfigSpec.BooleanValue HEAVY_CHARGE_SPRINT;

        /** How much the player's FOV should change while charging a heavy attack */
        public static final ModConfigSpec.ConfigValue<Double> HEAVY_CHARGE_FOV_STRENGTH;

        /** Whether sounds are played when charging up heavy attacks */
        public static final ModConfigSpec.BooleanValue HEAVY_CHARGE_SOUNDS;

        /** Whether attacks can start charging while the item is still equipping. */
        public static final ModConfigSpec.BooleanValue CHARGE_DURING_EQUIP;

        /** Whether to change weakness to be a percentage modifier */
        public static final ModConfigSpec.BooleanValue WEAKNESS_OVERHAUL;

        /** Whether to change strength to be a percentage modifier */
        public static final ModConfigSpec.BooleanValue STRENGTH_OVERHAUL;

        /** Leniency (in ticks) on the server for time-sensitive logic */
        public static final ModConfigSpec.ConfigValue<Double> NETWORK_LENIENCY;

        static {
                final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

                PROCEDURAL_WEAPON_TYPES = builder
                                .translation("config.critical_combat.procedural_weapon_types")
                                .define("procedural_weapon_types", true);

                TWO_HANDED_SPEED = builder
                                .translation("config.critical_combat.two_handed_speed")
                                .defineInRange("two_handed_speed", 1D, 0D, 4D);

                HEAT_PER_HIT = builder
                                .translation("config.critical_combat.heat_per_hit")
                                .defineInRange("heat_per_hit", 0.15D, 0D, 1D);

                HEAT_DRAIN = builder
                                .translation("config.critical_combat.heat_drain")
                                .define("heat_drain", 0.5D);

                HEAT_DAMAGE_SCALE = builder
                                .translation("config.critical_combat.heat_damage_scale")
                                .defineInRange("heat_damage_scale", 0.5D, 0D, 1D);

                HEAT_RESETS_ON_HURT = builder
                                .translation("config.critical_combat.heat_resets_on_hurt")
                                .define("heat_resets_on_hurt", true);

                COMBAT_WEAR_COOLDOWN = builder
                                .translation("config.critical_combat.combat_wear_cooldown")
                                .defineInRange("combat_wear_cooldown", 0.5D, 0D, Float.MAX_VALUE);

                CAN_ATTACK_ON_COOLDOWN = builder
                                .translation("config.critical_combat.can_attack_on_cooldown")
                                .define("can_attack_on_cooldown", false);

                SWING_SOUNDS = builder
                                .translation("config.critical_combat.swing_sounds")
                                .define("swing_sounds", true);

                SWING_PARTICLES = builder
                                .translation("config.critical_combat.swing_particles")
                                .define("swing_particles", true);

                HIT_SOUNDS = builder
                                .translation("config.critical_combat.hit_sounds")
                                .define("hit_sounds", true);

                HIT_PARTICLES = builder
                                .translation("config.critical_combat.hit_particles")
                                .define("hit_particles", true);

                WEAPON_BLOCK_PRIORITIZE_OFFHAND = builder
                                .translation("config.critical_combat.weapon_block_prioritize_offhand")
                                .define("weapon_block_prioritize_offhand", true);

                WEAPONS_BLOCK_EXPLOSIONS = builder
                                .translation("config.critical_combat.weapons_block_explosions")
                                .define("weapons_block_explosions", false);

                WEAPON_BLOCK_TIMER = builder
                                .translation("config.critical_combat.weapon_block_timer")
                                .defineInRange("weapon_block_timer", 0.5D, 0D, Float.MAX_VALUE);

                SHIELD_BLOCK_TIMER = builder
                                .translation("config.critical_combat.shield_block_timer")
                                .defineInRange("shield_block_timer", 0D, 0D, Float.MAX_VALUE);

                BLOCK_COOLDOWN_WEAK = builder
                                .translation("config.critical_combat.block_cooldown_weak")
                                .defineInRange("block_cooldown_weak", 2D, 0D, Float.MAX_VALUE);

                BLOCK_COOLDOWN_BROKEN = builder
                                .translation("config.critical_combat.block_cooldown_broken")
                                .defineInRange("block_cooldown_broken", 5D, 0D, Float.MAX_VALUE);

                AXES_DISABLE_BLOCKING = builder
                                .translation("config.critical_combat.axes_disable_blocking")
                                .define("axes_disable_blocking", true);

                TOGGLE_SCOOP_ANIMATION = builder
                                .translation("config.critical_combat.toggle_scoop_animation")
                                .define("toggle_scoop_animation", true);

                HEAVY_ALWAYS_DISABLES_BLOCK = builder
                                .translation("config.critical_combat.heavy_always_disables_block")
                                .define("heavy_always_disables_block", false);

                HEAVY_KNOCKBACK_SCALE = builder
                                .translation("config.critical_combat.heavy_knockback_scale")
                                .defineInRange("heavy_knockback_scale", 2D, 1D, Float.MAX_VALUE);

                HEAVY_CHARGE_SLOWDOWN = builder
                                .translation("config.critical_combat.heavy_charge_slowdown")
                                .defineInRange("heavy_charge_slowdown", 1D, 0D, 1D);

                HEAVY_CHARGE_SPRINT = builder
                                .translation("config.critical_combat.heavy_charge_sprint")
                                .define("heavy_charge_sprint", true);

                HEAVY_CHARGE_FOV_STRENGTH = builder
                                .translation("config.critical_combat.heavy_charge_fov_strength")
                                .defineInRange("heavy_charge_fov_strength", 0.15D, 0D, 1D);

                HEAVY_CHARGE_SOUNDS = builder
                                .translation("config.critical_combat.heavy_charge_sounds")
                                .define("heavy_charge_sounds", true);

                CHARGE_DURING_EQUIP = builder
                                .translation("config.critical_combat.charge_during_equip")
                                .define("charge_during_equip", false);

                WEAKNESS_OVERHAUL = builder
                                .translation("config.critical_combat.weakness_overhaul")
                                .define("weakness_overhaul", true);

                STRENGTH_OVERHAUL = builder
                                .translation("config.critical_combat.strength_overhaul")
                                .define("strength_overhaul", true);

                NETWORK_LENIENCY = builder
                                .translation("config.critical_combat.network_leniency")
                                .defineInRange("network_leniency", 2D, 0D, 20D);

                SPEC = builder.build();
        }
}
