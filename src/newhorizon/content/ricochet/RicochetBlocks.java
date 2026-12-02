package newhorizon.content.ricochet;

import arc.graphics.Color;
import arc.struct.ObjectMap;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.content.StatusEffects;
import mindustry.entities.part.RegionPart;
import mindustry.entities.pattern.ShootAlternate;
import mindustry.gen.Sounds;
import mindustry.graphics.Pal;
import mindustry.type.Category;
import mindustry.type.Item;
import mindustry.type.StatusEffect;
import mindustry.world.blocks.defense.turrets.ItemTurret;
import mindustry.world.draw.DrawTurret;
import mindustry.entities.part.DrawPart.PartProgress;
import newhorizon.content.NHStatusEffects;
import newhorizon.expand.bullets.ShieldStrip;
import newhorizon.expand.bullets.ricochet.AntiHeal;
import newhorizon.expand.bullets.ricochet.RicochetBulletType;

import static mindustry.type.ItemStack.with;

/**
 * The Ricochet: a turret whose bolt turns into lightning arcs on its first hit. The arcs jump from enemy to enemy (units and buildings,
 * and back to ones they already hit when nothing fresh is left), and how many times they jump, and what they do to everything they touch,
 * depends on the ammo.
 */
public class RicochetBlocks{
	public static final Color teal = Color.valueOf("4de3d0"), magenta = Color.valueOf("e04fb5");

	public static StatusEffect antiHeal, shieldLock;
	public static ItemTurret ricochet, heavyRicochet;
	public static RicochetBulletType copperBolt, graphiteBolt, blastBolt, thoriumBolt, pyratiteBolt, plastaniumBolt, siliconBolt, surgeBolt, phaseBolt;

	/** Ticks the Plastanium ammo keeps a target from healing. */
	public static final float antiHealTime = 60f * 8f;
	/** Ticks the Phase ammo keeps a shield from regenerating after it strips it. */
	public static final float shieldLockTime = 60f * 8f;

	public static void load(){
		antiHeal = new StatusEffect("anti-heal"){{
			color = Color.valueOf("a577ff");
			effect = Fx.sapped;
			effectChance = 0.08f;
		}};
		AntiHeal.status = antiHeal;
		AntiHeal.load();

		shieldLock = new StatusEffect("shield-lock"){{
			color = Color.valueOf("f4e68c");
			effect = Fx.shieldBreak;
			effectChance = 0.04f;
		}};
		ShieldStrip.status = shieldLock;
		ShieldStrip.load();

		ObjectMap<Item, RicochetBulletType> normal = boltSet(1f, 0, 31f);
		copperBolt = normal.get(Items.copper);
		graphiteBolt = normal.get(Items.graphite);
		blastBolt = normal.get(Items.blastCompound);
		thoriumBolt = normal.get(Items.thorium);
		pyratiteBolt = normal.get(Items.pyratite);
		plastaniumBolt = normal.get(Items.plastanium);
		siliconBolt = normal.get(Items.silicon);
		surgeBolt = normal.get(Items.surgeAlloy);
		phaseBolt = normal.get(Items.phaseFabric);

		ricochet = new ItemTurret("ricochet"){{
			requirements(Category.turret, with(Items.titanium, 120, Items.silicon, 100, Items.graphite, 80, Items.plastanium, 40));
			size = 3;
			health = 1500;
			range = 220f;
			reload = 26f;
			rotateSpeed = 6f;
			recoil = 2.5f;
			inaccuracy = 1.5f;
			maxAmmo = 40;
			ammoPerShot = 1;
			targetAir = true;
			targetGround = true;
			shootY = 10f;
			shootSound = Sounds.shootArc;
			coolant = consumeCoolant(0.2f);
			outlineColor = Pal.darkOutline;

			shoot = new ShootAlternate(){{
				spread = 7.5f;
			}};

			//Two plain barrel parts (the images already have their barrel at the left or right: a mirrored part would flip one of them onto the other).
			recoils = 2;
			drawer = new DrawTurret(){{
				for(int i = 0; i < 2; i++){
					int index = i;
					parts.add(new RegionPart("-barrel-" + (i == 0 ? "l" : "r")){{
						under = true;
						moveY = -3f;
						progress = PartProgress.recoil;
						recoilIndex = index;
						heatColor = magenta.cpy().a(0.8f);
					}});
				}
			}};

			ammo(
				Items.copper, copperBolt,
				Items.graphite, graphiteBolt,
				Items.blastCompound, blastBolt,
				Items.thorium, thoriumBolt,
				Items.pyratite, pyratiteBolt,
				Items.plastanium, plastaniumBolt,
				Items.silicon, siliconBolt,
				Items.surgeAlloy, surgeBolt,
				Items.phaseFabric, phaseBolt
			);
		}};

		//The better Ricochet: a bigger turret with a much longer reach, more jumps and harder bolts (its own set; the Ricochet's numbers do not change).
		ObjectMap<Item, RicochetBulletType> heavy = boltSet(1.3f, 4, 42f);
		Object[] heavyAmmo = new Object[heavy.size * 2];
		int ai = 0;
		for(ObjectMap.Entry<Item, RicochetBulletType> e : heavy){
			heavyAmmo[ai++] = e.key;
			heavyAmmo[ai++] = e.value;
		}
		heavyRicochet = new ItemTurret("heavy-ricochet"){{
			requirements(Category.turret, with(Items.titanium, 320, Items.silicon, 260, Items.graphite, 160, Items.plastanium, 140, Items.thorium, 120, Items.surgeAlloy, 40));
			size = 4;
			health = 3400;
			armor = 6f;
			range = 320f;
			reload = 18f;
			rotateSpeed = 5f;
			recoil = 3f;
			inaccuracy = 1f;
			maxAmmo = 60;
			ammoPerShot = 1;
			targetAir = true;
			targetGround = true;
			shootY = 12f;
			shootSound = Sounds.shootArc;
			coolant = consumeCoolant(0.3f);
			outlineColor = Pal.darkOutline;

			shoot = new ShootAlternate(){{
				spread = 9f;
				barrels = 3;
			}};

			recoils = 3;
			drawer = new DrawTurret(){{
				String[] names = {"l", "m", "r"};
				for(int i = 0; i < 3; i++){
					int index = i;
					parts.add(new RegionPart("-barrel-" + names[i]){{
						under = true;
						moveY = -3.5f;
						progress = PartProgress.recoil;
						recoilIndex = index;
						heatColor = magenta.cpy().a(0.8f);
					}});
				}
			}};

			ammo(heavyAmmo);
		}};
	}

	/**
	 * The eight ammos of the Ricochet and the Phase one: damage times {@code dm}, {@code extra} more jumps, and a flight of {@code life} ticks (31 for the
	 * Ricochet, longer for the turret with the longer range).
	 */
	public static ObjectMap<Item, RicochetBulletType> boltSet(float dm, int extra, float life){
		ObjectMap<Item, RicochetBulletType> m = new ObjectMap<>();
		RicochetBulletType b;

		m.put(Items.copper, bolt(10 + extra, Color.valueOf("f5a45d"), 12f * dm, StatusEffects.slow, life));
		m.put(Items.graphite, bolt(12 + extra, Color.valueOf("c8d0e0"), 17f * dm, StatusEffects.sapped, life));

		b = bolt(11 + extra, Color.valueOf("ff6b52"), 13f * dm, NHStatusEffects.weak, life);
		b.splashDamage = 16f * dm;
		b.splashDamageRadius = 30f;
		m.put(Items.blastCompound, b);

		b = bolt(13 + extra, Color.valueOf("f9a3c7"), 23f * dm, StatusEffects.melting, life);
		b.pierceArmor = true;
		m.put(Items.thorium, b);

		b = bolt(14 + extra, Color.valueOf("ffaa5f"), 12f * dm, StatusEffects.burning, life);
		b.splashDamage = 8f * dm;
		b.splashDamageRadius = 22f;
		b.incendChance = 0.5f;
		b.incendAmount = 1;
		b.incendSpread = 14f;
		m.put(Items.pyratite, b);

		b = bolt(15 + extra, Color.valueOf("a577ff"), 14f * dm, null, life);
		b.antiHeal = antiHealTime;
		m.put(Items.plastanium, b);

		b = bolt(16 + extra, Color.valueOf("86f0b4"), 13f * dm, StatusEffects.electrified, life);
		b.homingPower = 0.08f;
		b.homingRange = 70f;
		m.put(Items.silicon, b);

		b = bolt(24 + extra, Color.valueOf("ffe66a"), 18f * dm, NHStatusEffects.emp2, life);
		b.lightning = 2;
		b.lightningLength = 6;
		b.lightningDamage = 12f * dm;
		b.lightningColor = Color.valueOf("ffe66a");
		m.put(Items.surgeAlloy, b);

		//Strips the shield of every unit it reaches and keeps it from coming back; a force field cannot absorb it and a shield arc cannot turn it.
		b = bolt(18 + extra, Color.valueOf("f4e68c"), 10f * dm, null, life);
		b.stripShield = shieldLockTime;
		b.absorbable = false;
		b.reflectable = false;
		m.put(Items.phaseFabric, b);
		return m;
	}

	/** One ammo: a fast bolt that starts {@code n} arcs on its first hit. */
	/** A Ricochet bolt, with the default flight of 31 ticks (the Mothership's Tesla drone uses this one). */
	public static RicochetBulletType bolt(int n, Color c, float dmg, StatusEffect st){
		return bolt(n, c, dmg, st, 31f);
	}

	/** One ammo: a fast bolt that starts {@code n} arcs on its first hit. */
	/** A Ricochet bolt: {@code n} jumps, a colour, damage per hit and the status it gives (the Mothership's Tesla drone uses it too). */
	public static RicochetBulletType bolt(int n, Color c, float dmg, StatusEffect st, float flight){
		return new RicochetBulletType(8f, dmg){{
			maxBounces = n;
			bounceRange = 90f;
			hopDelay = 3f;
			arcColor = c;
			arcStatus = st;
			arcStatusDuration = 60f * 3f;
			status = st == null ? StatusEffects.none : st;
			statusDuration = 60f * 3f;
			lifetime = flight;
			width = 7f;
			height = 11f;
			backColor = trailColor = lightColor = hitColor = c;
			frontColor = Color.white;
			trailLength = 8;
			trailWidth = 1.6f;
			hitEffect = Fx.hitBulletColor;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.shootSmallSmoke;
			ammoMultiplier = 4f;
		}};
	}
}
