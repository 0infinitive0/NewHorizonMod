package newhorizon.content.nuke;

import arc.graphics.Color;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Tmp;
import arc.graphics.g2d.Draw;
import mindustry.content.Fx;
import mindustry.content.StatusEffects;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.abilities.ShieldArcAbility;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.gen.Bullet;
import mindustry.gen.MechUnit;
import mindustry.gen.Sounds;
import mindustry.io.SaveFileReader;
import mindustry.type.StatusEffect;
import mindustry.type.UnitType;
import newhorizon.NewHorizon;
import newhorizon.expand.units.ammo.Ammo;
import newhorizon.expand.units.ammo.AmmoStance;
import newhorizon.expand.units.ammo.AmmoSwitchAbility;
import newhorizon.expand.units.ammo.AmmoWeapon;
import newhorizon.expand.units.ammo.LightenedStatus;
import newhorizon.expand.units.ammo.OverloadStatus;
import newhorizon.expand.units.ammo.WeakenStatus;

/**
 * The Phalanx: a walker with a pair of machine guns that spin up while they keep firing, and a shield projector that holds an arc of shield
 * in front of it. It faces what it shoots at, so the shield is between it and its target; its sides and back are bare.
 * Its guns can be switched between kinds of ammunition ({@link AmmoSwitchAbility}).
 * While the guns fire it braces: it walks and turns far slower, which is the other way to get round the shield.
 */
public class PhalanxUnits{
	public static UnitType phalanx;
	/** On the Phalanx while its guns fire: it walks and turns at this share of its normal rate. */
	public static StatusEffect braced;
	/** Stacked on what the antigrav rounds hit: less weight, so pushes throw it further. */
	public static LightenedStatus lightened;
	/** Stacked on what the shock rounds hit: slower to move and to fire with every stack. */
	public static OverloadStatus overload;
	/** Stacked on what the weaken rounds hit: 1% less health a stack, half at most. */
	public static WeakenStatus weakened;
	/** What its guns can be loaded with, the standard rounds first. All of them fly as far (256), and it opens fire at 176. */
	public static Ammo[] ammo;

	public static void load(){
		//Content gets the mod's name put in front by the game. These once had it written in as well; saves from then still find them.
		for(String n : new String[]{"phalanx", "phalanx-braced", "lightened", "overload"}){
			SaveFileReader.fallback.put(NewHorizon.name(NewHorizon.name(n)), NewHorizon.name(n));
		}

		braced = new StatusEffect("phalanx-braced"){{
			speedMultiplier = 0.4f;
			color = Color.valueOf("ffb04a");
		}};

		lightened = new LightenedStatus("lightened"){{
			color = Color.valueOf("ff8ad8");
		}};

		overload = new OverloadStatus("overload"){{
			color = Color.valueOf("b48cff");
			ringGap = 7f;
		}};

		weakened = new WeakenStatus("weakened"){{
			color = Color.valueOf("8dff7a");
			ringGap = 10f;
		}};

		Effect blast = new Effect(10f, e -> {
			Draw.color(e.color);
			Lines.stroke(2f * e.fout());
			Lines.circle(e.x, e.y, 4f + 16f * e.finpow());
		});
		ammo = new Ammo[]{
			new Ammo("standard", new PhalanxRound(14f, "ffb04a")),
			//Through armor, and through up to three things in a row.
			new Ammo("piercing", new PhalanxRound(11f, "8ff0ff"){{
				pierce = true;
				pierceBuilding = true;
				pierceCap = 3;
				pierceArmor = true;
			}}),
			//Less on the one it hits, and the same blast on everything round it.
			new Ammo("explosive", new PhalanxRound(4f, "ff5a5a"){{
				splashDamage = 9f;
				splashDamageRadius = 20f;
				blastKnockback = 0.5f;
				hitEffect = despawnEffect = blast;
			}}),
			//Sets units alight and starts fires among blocks.
			new Ammo("incendiary", new PhalanxRound(9f, "ffd23f"){{
				status = StatusEffects.burning;
				statusDuration = 240f;
				makeFire = true;
				incendAmount = 1;
				incendChance = 0.15f;
				incendSpread = 4f;
			}}),
			//Overloads: what it hits walks and reloads slower with every hit, for 5 seconds from the last one.
			new Ammo("shock", new PhalanxRound(9f, "b48cff"){{
				status = overload;
				statusDuration = 60f * 5f;
			}}),
			//Shoves units back along the line of fire. The push is shared out over a unit's size: heavy ones barely give way.
			new Ammo("concussion", new PhalanxRound(5f, "5a8cff"){{
				knockback = 2.2f;
				impact = true;
				width = 10f;
				height = 11f;
			}}),
			//Takes the weight off what it hits, a stack a hit for 5 seconds; a light push of its own so the loss shows.
			new Ammo("antigrav", new PhalanxRound(6f, "ff8ad8"){{
				status = lightened;
				statusDuration = 60f * 5f;
				knockback = 0.3f;
				impact = true;
			}}),
			//Takes 1% of the health off what it hits, a stack a hit for 5 seconds from the last one, to half at 50.
			//Last in the list: a unit's saved choice is its place here.
			new Ammo("weaken", new PhalanxRound(7f, "8dff7a"){{
				status = weakened;
				statusDuration = 60f * 5f;
			}})
		};
		for(int i = 1; i < ammo.length; i++) ammo[i].stance = new AmmoStance(ammo[i]);
		for(int i = 1; i < ammo.length; i++){
			for(int j = 1; j < ammo.length; j++){
				if(i != j) ammo[i].stance.incompatibleStances.add(ammo[j].stance);
			}
		}

		phalanx = new UnitType("phalanx"){{
			constructor = MechUnit::create;
			speed = 0.55f;
			hitSize = 18f;
			health = 1500f;
			armor = 7f;
			rotateSpeed = 3f;
			outlineColor = Color.valueOf("14202a");
			//Thinner than the usual 3, which was heavy on guns this small.
			outlineRadius = 2;
			mechFrontSway = 0.6f;
			stepSound = Sounds.mechStep;
			stepSoundVolume = 0.5f;

			//The shield projector: an arc 160 degrees wide, always up while it has charge.
			abilities.add(new ShieldArcAbility(){{
				//Just outside the guns, which reach about 16 from the middle. It comes round to nearly level with the unit on both sides.
				radius = 22f;
				angle = 160f;
				width = 7f;
				max = 1600f;
				regen = 60f / 60f;
				cooldown = 60f * 8f;
				whenShooting = false;
			}});

			abilities.add(new AmmoSwitchAbility(ammo));

			//Twin guns, one each side. Each fires 3 shots a second, rising to 15 over three seconds of fire: 30 a second from the pair.
			weapons.add(new AmmoWeapon(NewHorizon.name("phalanx-gun")){{
				autoWhenPiloted = false;
				x = 11.5f;
				y = 0f;
				mirror = true;
				alternate = false;
				rotate = false;
				//a mirrored pair doubles this: each gun starts at 3 shots a second
				reload = 10f;
				rampSpeed = 5f;
				linearWarmup = true;
				shootWarmupSpeed = 1f / 180f;
				shootY = 9f;
				recoil = 1.2f;
				inaccuracy = 3f;
				shootCone = 25f;
				shootSound = Sounds.shoot;
				//Firing braces it: slow to walk and to turn until half a second after the last shot.
				shootStatus = braced;
				shootStatusDuration = 30f;
				bullet = ammo[0].bullet;
			}});
		}

			//The ammunition buttons go after the ones every ground unit has.
			@Override
			public void init(){
				super.init();
				for(Ammo a : PhalanxUnits.ammo){
					if(a.stance != null) stances.add(a.stance);
				}
			}
		};
	}

	/** A round from the Phalanx's guns: fast, gone at 256. The unit still picks its fights at 176. */
	private static class PhalanxRound extends BasicBulletType{
		/** A push on every enemy caught in the blast, away from it, on the same scale as {@link #knockback}. The game's splash has none of its own. */
		float blastKnockback;

		PhalanxRound(float damage, String color){
			super(16f, damage);
			//The bullet flies 256, but the range the unit goes by stays 176: it opens fire no sooner than before.
			lifetime = 16f;
			rangeOverride = 176f;
			width = 7f;
			height = 13f;
			shrinkY = 0f;
			trailLength = 5;
			trailWidth = 1.4f;
			backColor = lightColor = hitColor = trailColor = Color.valueOf(color);
			frontColor = Color.white;
			hitEffect = despawnEffect = Fx.hitBulletColor;
			shootEffect = Fx.shootSmall;
			smokeEffect = Fx.none;
		}

		@Override
		public void hit(Bullet b, float x, float y){
			super.hit(b, x, y);
			if(blastKnockback <= 0f || b.absorbed) return;
			float reach = splashDamageRadius;
			Units.nearbyEnemies(b.team, x - reach, y - reach, reach * 2f, reach * 2f, unit -> {
				if(!unit.within(x, y, reach + unit.hitSize / 2f)) return;
				//Along the shot, leaning outward for one off to the side. Not simply away from the blast: a fast round is often past the middle
				//of what it struck by the time it goes off, and that unit would be thrown back towards the gun.
				Tmp.v2.trns(b.rotation(), 1f);
				float side = Mathf.clamp(((unit.y - y) * Tmp.v2.x - (unit.x - x) * Tmp.v2.y) / reach, -1f, 1f);
				Tmp.v1.set(Tmp.v2.x - Tmp.v2.y * side, Tmp.v2.y + Tmp.v2.x * side);
				//impulse() divides by the unit's full weight: make up what Lightened has taken off.
				Tmp.v1.setLength(blastKnockback * 80f * unit.type.knockbackMultiplier * unit.mass() / LightenedStatus.massOf(unit));
				unit.impulse(Tmp.v1);
			});
		}
	}
}
