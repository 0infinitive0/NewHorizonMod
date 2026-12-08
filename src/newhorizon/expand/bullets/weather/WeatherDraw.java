package newhorizon.expand.bullets.weather;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.math.Rand;
import arc.util.Time;
import mindustry.gen.Bullet;
import mindustry.graphics.Layer;

/** The look of a local storm: a dark cloud that fades in and out over the area, and rain streaks falling through it. */
public class WeatherDraw{
	private static final Rand rand = new Rand();

	/** How present the cloud is now: it builds up over the first second and thins out over the last. */
	public static float fade(Bullet b, float lifetime){
		return Mathf.curve(b.time, 0f, 60f) * (1f - Mathf.curve(b.time, lifetime - 60f, lifetime));
	}

	/** The cloud: a few overlapping dark discs and a soft edge ring, and falling streaks of the given colour. */
	public static void cloud(Bullet b, float radius, float lifetime, Color color){
		float f = fade(b, lifetime);
		if(f < 0.01f) return;

		Draw.z(Layer.flyingUnit + 1f);
		rand.setSeed(b.id * 977L);
		for(int i = 0; i < 7; i++){
			float a = rand.random(360f), d = rand.random(0.1f, 0.65f) * radius;
			float r = radius * rand.random(0.32f, 0.5f);
			float drift = Mathf.sin(Time.time / 90f + i * 1.7f) * radius * 0.03f;
			Draw.color(Color.valueOf("14161c"), 0.16f * f);
			Fill.circle(b.x + Mathf.cosDeg(a) * d + drift, b.y + Mathf.sinDeg(a) * d, r);
		}
		Draw.color(Color.valueOf("14161c"), 0.1f * f);
		Fill.circle(b.x, b.y, radius * 0.95f);
		Draw.color(color, 0.35f * f);
		Lines.stroke(1.2f);
		Lines.circle(b.x, b.y, radius);

		//Streaks of rain: each one has its own place and phase and falls the same way.
		int streaks = (int)(radius * 0.45f);
		Draw.color(color, 0.55f * f);
		Lines.stroke(1f);
		for(int i = 0; i < streaks; i++){
			rand.setSeed(b.id * 31L + i * 7919L);
			float a = rand.random(360f), d = Mathf.sqrt(rand.nextFloat()) * radius;
			float phase = (Time.time / 18f + rand.nextFloat()) % 1f;
			float x = b.x + Mathf.cosDeg(a) * d, y = b.y + Mathf.sinDeg(a) * d + 60f * (1f - phase);
			Lines.line(x, y, x - 1.5f, y + 7f);
		}
		Draw.reset();
	}
}
