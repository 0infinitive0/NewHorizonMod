package newhorizon.content.nuke;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.entities.abilities.MoveEffectAbility;
import mindustry.gen.Sounds;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import newhorizon.NewHorizon;
import newhorizon.expand.units.maw.MawFx;
import newhorizon.expand.units.torpedo.TorpedoBlastBulletType;
import newhorizon.expand.units.torpedo.TorpedoUnitType;

/**
 * The torpedo: a missile unit that sails on water. It is a unit type only, with nothing yet that launches it. It homes on what is in front of it,
 * goes off on touching it or when its fuel (fourteen seconds) runs out, and its blast is made for ships: a naval unit takes two and a half times as
 * much as anything else, and buildings only a little over half.
 */
public class TorpedoUnits{
	public static UnitType torpedo;

	public static void load(){
		Color glow = Color.valueOf("7fe0ff");
		//The game puts the mod's name in front of it; it once had it written in as well, and saves from then still find it.
		mindustry.io.SaveFileReader.fallback.put(NewHorizon.name(NewHorizon.name("torpedo")), NewHorizon.name("torpedo"));

		torpedo = new TorpedoUnitType("torpedo"){{
			outlineColor = Color.valueOf("14202a");
			//Half of this at launch (the AI doubles it while it has an open line to its target).
			speed = 2f;
			accel = 0.15f;
			drag = 0.08f;
			rotateSpeed = 4f;
			baseRotateSpeed = 4f;
			lifetime = 60f * 14f;
			health = 60f;
			armor = 0f;
			//Frail and not a target: turrets and units never pick it, but a bullet or blast that happens to reach it still hurts (missile units are
			//not hittable by default, so that is turned back on).
			hittable = true;
			targetable = false;
			hitSize = 14f;
			//It looks for ships 800 away, turns on the nearest and goes off when it is within 36 of it.
			range = 14f;
			maxRange = 800f;
			singleTarget = true;
			homingDelay = 24f;
			targetAir = false;
			targetPriority = 0f;
			faceTarget = true;
			trailLength = 24;
			trailColor = engineColor = glow;
			engineSize = 2.6f;
			engineOffset = 20f;
			engineLayer = mindustry.graphics.Layer.effect;
			waveTrailX = 0f;
			waveTrailY = -20f;
			trailScl = 1.6f;
			deathExplosionEffect = Fx.none;
			loopSoundVolume = 0.06f;

			abilities.add(new MoveEffectAbility(){{
				effect = MawFx.torpedoWake;
				rotation = 180f;
				y = -20f;
				color = Color.valueOf("bfeaff");
				interval = 9f;
			}});

			weapons.add(new Weapon(){{
				shootCone = 360f;
				mirror = false;
				reload = 1f;
				shootOnDeath = true;
				shootSound = Sounds.explosionPlasmaSmall;
				bullet = new TorpedoBlastBulletType(900f, 95f){{
					navalDamage = 1350f;
					despawnHit = true;
					rangeOverride = 36f;
					collidesAir = false;
					buildingDamageMultiplier = 0.55f;
					scaledSplashDamage = true;
					hitColor = lightColor = trailColor = glow;
					hitShake = despawnShake = 8f;
					hitSound = despawnSound = Sounds.none;
					shootEffect = Fx.massiveExplosion;
				}};
			}});
		}};
	}
}
