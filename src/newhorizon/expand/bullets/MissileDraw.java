package newhorizon.expand.bullets;

import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Tmp;

/** Draws a missile out of shapes (a body, a nose cone, fins and an exhaust flame), so it looks like a missile whatever sprites exist. */
public class MissileDraw{
	/**
	 * Draws a missile with its nose at the end of {@code rotation}. {@code length} and {@code width} are the body's size in world units, {@code nose}
	 * the colour of the cone (and of a band behind it), {@code flame} the colour of the exhaust. The flame flickers with {@code time}.
	 */
	public static void draw(float x, float y, float rotation, float length, float width, Color body, Color nose, Color fin, Color flame, float time){
		float cos = Mathf.cosDeg(rotation), sin = Mathf.sinDeg(rotation);
		float tail = -length * 0.5f, cone = length * 0.2f, noseX = length * 0.5f;
		float w = width * 0.5f;

		//the exhaust, behind everything
		float flick = 0.8f + 0.2f * Mathf.sin(time * 1.7f);
		Draw.blend(Blending.additive);
		Draw.color(flame, 0.85f);
		tri(x, y, cos, sin, tail + 1f, w * 0.7f, tail + 1f, -w * 0.7f, tail - length * 0.8f * flick, 0f);
		Draw.color(Color.white, 0.9f);
		tri(x, y, cos, sin, tail + 1f, w * 0.35f, tail + 1f, -w * 0.35f, tail - length * 0.4f * flick, 0f);
		Draw.blend();

		//the fins
		Draw.color(fin);
		tri(x, y, cos, sin, tail, w, tail + length * 0.3f, w, tail - length * 0.05f, w * 2.1f);
		tri(x, y, cos, sin, tail, -w, tail + length * 0.3f, -w, tail - length * 0.05f, -w * 2.1f);

		//the body
		Draw.color(body);
		quad(x, y, cos, sin, tail, w, noseX - cone, w);
		//a band, then the warhead
		Draw.color(nose);
		quad(x, y, cos, sin, noseX - cone - length * 0.12f, w, noseX - cone, w);
		tri(x, y, cos, sin, noseX - cone, w, noseX - cone, -w, noseX, 0f);
		Draw.color(Color.white, 0.5f);
		quad(x, y, cos, sin, tail + length * 0.1f, w * 0.35f, noseX - cone - length * 0.15f, w * 0.35f);
		Draw.reset();
	}

	/** A rectangle along the missile from {@code a} to {@code b}, {@code half} either side of its axis. */
	private static void quad(float x, float y, float cos, float sin, float a, float half, float b, float half2){
		Fill.quad(
			x + cos * a - sin * half, y + sin * a + cos * half,
			x + cos * a + sin * half, y + sin * a - cos * half,
			x + cos * b + sin * half2, y + sin * b - cos * half2,
			x + cos * b - sin * half2, y + sin * b + cos * half2);
	}

	/** A triangle, its corners given as (along, across) pairs in the missile's own frame. */
	private static void tri(float x, float y, float cos, float sin, float a1, float c1, float a2, float c2, float a3, float c3){
		Fill.tri(
			x + cos * a1 - sin * c1, y + sin * a1 + cos * c1,
			x + cos * a2 - sin * c2, y + sin * a2 + cos * c2,
			x + cos * a3 - sin * c3, y + sin * a3 + cos * c3);
	}
}
