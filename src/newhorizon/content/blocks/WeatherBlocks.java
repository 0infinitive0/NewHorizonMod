package newhorizon.content.blocks;

import arc.graphics.Color;
import mindustry.content.Items;
import mindustry.type.Category;
import newhorizon.content.nuke.NukeBullets;
import newhorizon.expand.block.defence.BlightMine;
import newhorizon.expand.block.weather.WeatherCrafter;
import newhorizon.expand.bullets.nuke.MeteorStormBulletType;
import newhorizon.expand.bullets.nuke.QuakeBulletType;
import newhorizon.expand.bullets.nuke.TornadoBulletType;
import newhorizon.expand.bullets.weather.BlizzardBulletType;
import newhorizon.expand.bullets.weather.LightningStormBulletType;
import newhorizon.expand.bullets.weather.NapalmRainBulletType;
import newhorizon.expand.bullets.weather.WeatherLook;

import static mindustry.type.ItemStack.with;

/**
 * The Weather Crafter and its three local storms (a meteor shower, a lightning storm and a napalm rain, all of which spare the team that casts
 * them), and the Blight Mine.
 */
public class WeatherBlocks{
	public static MeteorStormBulletType meteorStrike;
	public static LightningStormBulletType lightningStorm;
	public static NapalmRainBulletType napalmRain;
	public static WeatherCrafter weatherCrafter;
	public static BlightMine blightMine;

	public static WeatherLook meteorLook, lightningLook, napalmLook, tornadoLook, quakeLook, blizzardLook;
	public static TornadoBulletType tornado;
	public static QuakeBulletType quake;
	public static BlizzardBulletType blizzard;

	public static void load(){
		//Ember sky: a dark brown cloud with a hot underside that pulses as each meteor leaves it, and ash and embers drifting down.
		meteorLook = new WeatherLook(Color.valueOf("3a2d29"), Color.valueOf("ff8a3a"), Color.valueOf("ffb067"), WeatherLook.Fall.embers);
		meteorLook.glowAlpha = 0.5f;
		meteorLook.pulsePeriod = 12f;
		//Thunderstorm: a cold, dark cloud with a pale glow and fast slanting rain.
		lightningLook = new WeatherLook(Color.valueOf("2a3140"), Color.valueOf("a9d8ff"), Color.valueOf("c8e4ff"), WeatherLook.Fall.streaks);
		lightningLook.wind = 0.35f;
		lightningLook.glowAlpha = 0.12f;
		//Fire rain: a dark red-brown cloud, glowing drops, a glowing ground and embers rising from it.
		napalmLook = new WeatherLook(Color.valueOf("3a2220"), Color.valueOf("ff6a2a"), Color.valueOf("ff9a3c"), WeatherLook.Fall.drops);
		napalmLook.wind = 0.1f;
		napalmLook.glowAlpha = 0.35f;
		napalmLook.pulsePeriod = 140f;
		napalmLook.risingEmbers = true;
		napalmLook.groundGlow = true;

		//Eight seconds of meteors over 18 tiles, one every 12 ticks, each a 34-wide blast of 450.
		//Tornado: a grey storm cloud over the funnel. Earthquake: only its casting circle is used (the quake draws its own cracks). Blizzard: a pale cloud,
		//snow blown by a strong wind, frost on the ground and a low haze.
		tornadoLook = new WeatherLook(Color.valueOf("4b5563"), Color.valueOf("b7c4d6"), Color.valueOf("d9e8ff"), WeatherLook.Fall.none);
		tornadoLook.glowAlpha = 0f;
		quakeLook = new WeatherLook(Color.valueOf("5a4636"), Color.valueOf("c49a6c"), Color.valueOf("b08968"), WeatherLook.Fall.none);
		blizzardLook = new WeatherLook(Color.valueOf("7f93a8"), Color.valueOf("cfeaff"), Color.valueOf("ffffff"), WeatherLook.Fall.flakes);
		blizzardLook.wind = 0.6f;
		blizzardLook.glowAlpha = 0.1f;
		blizzardLook.frost = true;
		blizzardLook.haze = true;

		meteorStrike = new MeteorStormBulletType(){{
			radius = 144f;
			duration = 60f * 16f;
			interval = 12f;
			fall = 48f;
			impactRadius = 34f;
			impactDamage = 450f;
			color = Color.valueOf("d9822b");
			look = meteorLook;
			enemiesOnly = true;
		}};

		lightningStorm = new LightningStormBulletType();
		lightningStorm.look = lightningLook;
		napalmRain = new NapalmRainBulletType();
		napalmRain.look = napalmLook;

		tornado = new TornadoBulletType(){{
			radius = 130f;
			lifetime = 60f * 20f;
			color = Color.valueOf("9bb7d4");
			enemiesOnly = true;
			look = tornadoLook;
		}};

		//Forty-eight waves in twelve seconds, each 1.75% of an enemy building's health in the middle.
		quake = new QuakeBulletType(){{
			radius = 200f;
			lifetime = 60f * 12f;
			buildingPercent = 0.0175f;
			unitDamage = 6f;
			color = Color.valueOf("b08968");
			enemiesOnly = true;
			look = quakeLook;
		}};

		blizzard = new BlizzardBulletType();
		blizzard.look = blizzardLook;

		weatherCrafter = new WeatherCrafter("weather-crafter"){{
			requirements(Category.effect, with(Items.phaseFabric, 120, Items.surgeAlloy, 150, Items.plastanium, 150, Items.thorium, 250, Items.silicon, 350));
			health = 4200;
			armor = 6f;
			consumePower(6f);
			storms = new mindustry.entities.bullet.BulletType[]{meteorStrike, lightningStorm, napalmRain, tornado, quake, blizzard};
			looks = new WeatherLook[]{meteorLook, lightningLook, napalmLook, tornadoLook, quakeLook, blizzardLook};
		}};

		blightMine = new BlightMine("blight-mine"){{
			requirements(Category.effect, with(Items.sporePod, 20, Items.silicon, 30, Items.titanium, 15, Items.lead, 20));
			health = 60;
		}};
	}
}
