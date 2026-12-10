package newhorizon.expand.bullets.weather;

import arc.graphics.Color;

/** How one kind of storm looks: the colours of its cloud and what falls out of it. Drawn by {@link WeatherDraw}. */
public class WeatherLook{
	public enum Fall{
		none, streaks, embers, drops, flakes
	}

	/** The body of the cloud, its dark tone. */
	public Color tint = Color.valueOf("2c3442");
	/** The glow on the underside, the ring on the ground and the casting circle. */
	public Color glow = Color.valueOf("8fc4ff");
	/** What falls out of it. */
	public Color fallColor = Color.valueOf("c8e4ff");
	public Fall fall = Fall.streaks;
	/** How far the rain leans (streaks and drops), as a share of its length. */
	public float wind = 0.3f;
	/** How bright the glow under the cloud is, and how often it pulses (in ticks; zero means a steady glow). */
	public float glowAlpha = 0.15f, pulsePeriod = 0f;
	/** Embers that rise from the ground under the cloud, and a glow on that ground. */
	public boolean risingEmbers, groundGlow;
	/** A pale frost on the ground under the cloud, and a low white haze drifting through it. */
	public boolean frost, haze;
	/** How thick the haze is, as a multiple of the usual. */
	public float hazeAlpha = 1f;

	public WeatherLook(){
	}

	public WeatherLook(Color tint, Color glow, Color fallColor, Fall fall){
		this.tint = tint;
		this.glow = glow;
		this.fallColor = fallColor;
		this.fall = fall;
	}
}
