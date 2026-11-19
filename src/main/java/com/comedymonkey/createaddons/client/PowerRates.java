package com.comedymonkey.createaddons.client;

import com.comedymonkey.createaddons.config.CMConfig;

/**
 * The server's power settings that the Electric Motor's, the Clockwork Dynamo's and the Geothermal Turbine's screens read
 * out: what a stress unit costs, what the dynamo keeps of it, what a Lava Generator and a turbine make, the most stress a
 * motor takes, and what a turbine burns. A screen takes them as it opens. A Dailies recording keeps them with the screen,
 * because it plays back with no server and so with none of its settings, and would otherwise read out the defaults.
 */
public record PowerRates(double fePerStress, double dynamoEfficiency, int generatorFe, int turbineFe, int maxStress, int turbineLava,
						 int turbineWater) {

	/** The settings as they stand now (their defaults before the server's have loaded). */
	public static PowerRates current() {
		CMConfig.Server s = CMConfig.SERVER;
		return new PowerRates(s.motorFePerStress(), s.dynamoEfficiency(), s.generatorFePerTick(), s.turbineFePerTick(), s.motorMaxStress(),
			s.turbineLavaPerSecond(), s.turbineWaterPerSecond());
	}

	/** One Lava Generator's worth of stress. */
	public double generatorStress() {
		return generatorFe / Math.max(1e-6, fePerStress);
	}

	/** One Geothermal Turbine's worth of stress. */
	public double turbineStress() {
		return turbineFe / Math.max(1e-6, fePerStress);
	}

	/** What a motor taking this much stress uses, in FE a tick. */
	public double motorUsage(int stress) {
		return stress * fePerStress;
	}

	/** What a dynamo taking this much stress makes, in FE a tick. */
	public double dynamoOutput(int stress) {
		return stress * fePerStress * dynamoEfficiency;
	}
}
