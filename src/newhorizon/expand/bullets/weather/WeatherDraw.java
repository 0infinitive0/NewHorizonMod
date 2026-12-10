package newhorizon.expand.bullets.weather;

import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Interp;
import arc.math.Mathf;
import arc.math.Rand;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.gen.Bullet;
import mindustry.graphics.Layer;

/**
 * The look of a local storm, drawn from the bullet's age alone (and a random generator seeded with its id), so every machine draws the same
 * thing: a casting circle on the ground, a cloud that builds up over it, whatever falls out of it, and the cloud thinning out at the end.
 * All the numbers worth tuning are at the top.
 */
public class WeatherDraw{
	/** Ticks the casting circle takes to open, and when it starts and finishes fading. */
	public static final float castOpen = 40f, castFadeStart = 70f, castFadeEnd = 120f;
	/** When the cloud starts building, how long it takes, and how long it takes to clear at the end. */
	public static final float formStart = 30f, formTime = 90f, clearTime = 90f;
	/** Puffs in a cloud, their size as shares of the radius, and how opaque one stack of three circles is. */
	public static final int puffs = 24;
	public static final float puffMin = 0.2f, puffMax = 0.34f, puffAlpha = 0.5f;
	/** Falling things in a storm per unit of radius, and how high they fall from. */
	public static final float fallDensity = 0.45f, fallHeight = 70f;

	private static final Rand rand = new Rand();

	/** How present the cloud is now: zero before it forms, one when it is full, back to zero as it clears. */
	public static float fade(Bullet b, float lifetime){
		return Mathf.curve(b.time, formStart, formStart + formTime) * (1f - Mathf.curve(b.time, lifetime - clearTime, lifetime));
	}

	/** The whole storm: ground, then cloud, then rain. */
	public static void cloud(Bullet b, float radius, float lifetime, WeatherLook look){
		if(look == null) return;
		castingCircle(b, radius, look);
		float form = Mathf.curve(b.time, formStart, formStart + formTime);
		float clear = Mathf.curve(b.time, lifetime - clearTime, lifetime);
		float f = form * (1f - clear);
		if(f < 0.01f){
			Draw.reset();
			return;
		}
		ground(b, radius, f, look);
		fall(b, radius, f, look);
		body(b, radius, form, clear, look);
		if(look.haze) haze(b, radius, f, look);
		Draw.reset();
	}

	/** Runes on the ground that open, turn and fade while the cloud gathers, with a thin pillar of light in the middle. */
	public static void castingCircle(Bullet b, float radius, WeatherLook look){
		float open = Interp.pow2Out.apply(Mathf.curve(b.time, 0f, castOpen));
		float a = open * (1f - Mathf.curve(b.time, castFadeStart, castFadeEnd));
		if(a < 0.01f) return;
		Draw.z(Layer.debris + 1f);
		float r = radius * (0.3f + 0.7f * open);
		Draw.color(look.glow, 0.8f * a);
		Lines.stroke(2f);
		Lines.circle(b.x, b.y, r);
		Lines.stroke(1.2f);
		Lines.circle(b.x, b.y, r * 0.62f);
		float spin = b.time * 1.6f;
		for(int i = 0; i < 12; i++){
			float ang = spin + i * 30f;
			Lines.lineAngle(b.x + Mathf.cosDeg(ang) * r * 0.9f, b.y + Mathf.sinDeg(ang) * r * 0.9f, ang, r * 0.1f);
		}
		Lines.stroke(1.4f);
		Lines.poly(b.x, b.y, 3, r * 0.5f, -spin * 1.4f);
		Lines.poly(b.x, b.y, 3, r * 0.5f, -spin * 1.4f + 180f);
		float pillar = Mathf.curve(b.time, 10f, 40f) * (1f - Mathf.curve(b.time, 70f, castFadeEnd));
		if(pillar > 0.01f){
			Draw.blend(Blending.additive);
			Draw.color(look.glow, 0.5f * pillar);
			Lines.stroke(5f * pillar + 1f);
			Lines.line(b.x, b.y, b.x, b.y + 150f * pillar);
			Draw.blend();
		}
	}

	/** On the ground under the cloud: a soft shadow, a glow in the storm's colour if it has one, and the ring that marks the area. */
	public static void ground(Bullet b, float radius, float f, WeatherLook look){
		Draw.z(Layer.debris + 0.5f);
		Draw.color(Color.black, 0.2f * f);
		Fill.circle(b.x, b.y, radius * 0.96f);
		if(look.groundGlow){
			Draw.blend(Blending.additive);
			Draw.color(look.glow, (0.1f + 0.05f * Mathf.absin(Time.time, 40f, 1f)) * f);
			Fill.circle(b.x, b.y, radius * 0.9f);
			Draw.blend();
		}
		if(look.frost){
			//A pale frost: a wide veil with a brighter patch in the middle.
			Draw.color(look.glow, 0.16f * f);
			Fill.circle(b.x, b.y, radius * 0.96f);
			Draw.color(Color.white, 0.1f * f);
			Fill.circle(b.x, b.y, radius * 0.6f);
		}
		Draw.z(Layer.debris + 1f);
		Draw.color(look.glow, 0.3f * f);
		Lines.stroke(1.2f);
		Lines.circle(b.x, b.y, radius);
	}

	/** The cloud: overlapping puffs, each three circles lit from the top right. Built from the middle outward, cleared from the edge inward. */
	public static void body(Bullet b, float radius, float form, float clear, WeatherLook look){
		Draw.z(Layer.flyingUnit + 1f);
		rand.setSeed(b.id * 977L);
		float pulse = look.pulsePeriod > 0f ? Mathf.pow(1f - (b.time % look.pulsePeriod) / look.pulsePeriod, 2f) : Mathf.absin(Time.time, 50f, 1f) * 0.5f;
		for(int i = 0; i < puffs; i++){
			float far = i < 8 ? rand.random(0.7f, 0.95f) : Mathf.sqrt(rand.random(0.05f, 0.7f));
			float ang = rand.random(360f) + b.time * (i % 2 == 0 ? 0.04f : -0.03f);
			float size = radius * rand.random(puffMin, puffMax);
			float phase = rand.random(6.28f);
			//Inner puffs come first on the way in and go last on the way out.
			float grow = Interp.smooth.apply(Mathf.curve(form, far * 0.5f, far * 0.5f + 0.5f));
			float keep = 1f - Interp.smooth.apply(Mathf.curve(clear, (1f - far) * 0.5f, (1f - far) * 0.5f + 0.5f));
			float s = grow * keep;
			if(s < 0.01f) continue;
			float r = size * (0.5f + 0.5f * s) * (1f + 0.06f * Mathf.sin(Time.time / 38f + phase));
			float x = b.x + Mathf.cosDeg(ang) * far * radius * 0.82f, y = b.y + Mathf.sinDeg(ang) * far * radius * 0.82f;
			float al = puffAlpha * s;

			Draw.color(Tmp.c1.set(look.tint).mul(0.8f), 0.45f * al);
			Fill.circle(x - r * 0.08f, y - r * 0.12f, r);
			Draw.color(look.tint, 0.4f * al);
			Fill.circle(x, y, r * 0.85f);
			Draw.color(Tmp.c1.set(look.tint).lerp(Color.white, 0.3f), 0.32f * al);
			Fill.circle(x + r * 0.2f, y + r * 0.22f, r * 0.5f);

			if(look.glowAlpha > 0f){
				Draw.blend(Blending.additive);
				Draw.color(look.glow, look.glowAlpha * (0.6f + 0.8f * pulse) * s);
				Fill.circle(x - r * 0.1f, y - r * 0.5f, r * 0.55f);
				Draw.blend();
			}
		}
	}

	/** A low white haze: wide soft puffs that drift sideways close to the ground. */
	public static void haze(Bullet b, float radius, float f, WeatherLook look){
		Draw.z(Layer.flyingUnit + 0.2f);
		for(int i = 0; i < 12; i++){
			rand.setSeed(b.id * 53L + i * 6151L);
			float a = rand.random(360f), d = Mathf.sqrt(rand.nextFloat()) * radius * 0.85f;
			float drift = ((b.time * rand.random(0.15f, 0.35f) / radius + rand.nextFloat()) % 1f - 0.5f) * radius * 0.5f;
			float r = radius * rand.random(0.18f, 0.3f);
			Draw.color(Color.white, look.glow, 0.4f);
			Draw.alpha(Math.min(0.9f, 0.09f * look.hazeAlpha) * f);
			Fill.circle(b.x + Mathf.cosDeg(a) * d + drift, b.y + Mathf.sinDeg(a) * d * 0.8f + Mathf.sin(b.time / 50f + i) * 4f, r);
		}
	}

	/** What falls out of the cloud, and what rises from the ground under it. */
	public static void fall(Bullet b, float radius, float f, WeatherLook look){
		if(look.fall == WeatherLook.Fall.none && !look.risingEmbers) return;
		Draw.z(Layer.flyingUnit + 0.5f);
		int n = (int)(radius * fallDensity * (look.fall == WeatherLook.Fall.flakes ? 2f : 1f));
		for(int i = 0; i < n; i++){
			rand.setSeed(b.id * 31L + i * 7919L);
			float a = rand.random(360f), d = Mathf.sqrt(rand.nextFloat()) * radius;
			float speed = rand.random(0.8f, 1.3f);
			float phase = (b.time / (look.fall == WeatherLook.Fall.embers ? 70f : look.fall == WeatherLook.Fall.flakes ? 42f : 16f) * speed + rand.nextFloat()) % 1f;
			float gx = b.x + Mathf.cosDeg(a) * d, gy = b.y + Mathf.sinDeg(a) * d;
			//Raindrops fall from the cloud to the ground; embers drift down slowly with a sway.
			float height = fallHeight * (1f - phase);
			float al = f * Mathf.curve(phase, 0f, 0.1f) * (1f - Mathf.curve(phase, 0.92f, 1f));
			switch(look.fall){
				case streaks -> {
					float len = 8f;
					Draw.color(look.fallColor, 0.6f * al);
					Lines.stroke(1f);
					Lines.line(gx + look.wind * height, gy + height, gx + look.wind * (height + len), gy + height + len);
				}
				case drops -> {
					float len = 11f;
					Draw.color(look.glow, 0.5f * al);
					Lines.stroke(1.6f);
					Lines.line(gx + look.wind * height, gy + height, gx + look.wind * (height + len), gy + height + len);
					Draw.color(Color.white, look.fallColor, 0.4f);
					Draw.alpha(al);
					Fill.circle(gx + look.wind * height, gy + height, 1.5f);
				}
				case flakes -> {
					//Blown sideways by the wind, tumbling a little as they come down.
					float sway = Mathf.sin(b.time / 17f + i) * 4f;
					Draw.color(Color.white, look.fallColor, 0.3f);
					Draw.alpha(0.8f * al);
					Fill.circle(gx + look.wind * height * 1.6f + sway, gy + height, 1.1f + (i % 3) * 0.5f);
				}
				case embers -> {
					float sway = Mathf.sin(b.time / 24f + i) * 3f;
					Draw.color(look.fallColor, Color.gray, phase);
					Draw.alpha(0.8f * al);
					Fill.circle(gx + sway, gy + height, 1f + (i % 3) * 0.35f);
				}
				default -> {
				}
			}
		}
		if(look.risingEmbers){
			Draw.blend(Blending.additive);
			for(int i = 0; i < n / 3; i++){
				rand.setSeed(b.id * 17L + i * 104729L);
				float a = rand.random(360f), d = Mathf.sqrt(rand.nextFloat()) * radius * 0.9f;
				float phase = (b.time / 90f * rand.random(0.7f, 1.2f) + rand.nextFloat()) % 1f;
				Draw.color(look.glow, 0.7f * f * (1f - phase));
				Fill.circle(b.x + Mathf.cosDeg(a) * d + Mathf.sin(b.time / 20f + i) * 3f, b.y + Mathf.sinDeg(a) * d + phase * 28f, 1.2f * (1f - phase * 0.5f));
			}
			Draw.blend();
		}
	}
}
